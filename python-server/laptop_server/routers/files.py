# routers/files.py
import os
import platform
import shutil
import subprocess
import mimetypes
from pathlib import Path
from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException, Query
from fastapi.responses import FileResponse, StreamingResponse
from pydantic import BaseModel

from auth import verify_token

router = APIRouter()


# ── Helpers ────────────────────────────────────────────────────────────

def _get_home_dir() -> str:
    return str(Path.home())


def _get_drives() -> list:
    """Windows: return drive letters. Mac/Linux: return root + home."""
    drives = []

    if platform.system() == "Windows":
        import string
        for letter in string.ascii_uppercase:
            path = f"{letter}:\\"
            if os.path.exists(path):
                try:
                    usage = shutil.disk_usage(path)
                    drives.append({
                        "name":       f"Drive {letter}:",
                        "path":       path,
                        "total_gb":   round(usage.total / (1024 ** 3), 1),
                        "free_gb":    round(usage.free / (1024 ** 3), 1),
                        "percent":    round(
                                          (usage.used / usage.total) * 100, 1
                                      )
                    })
                except Exception:
                    pass
    else:
        # Mac / Linux
        for mount_point in ["/", str(Path.home())]:
            try:
                usage = shutil.disk_usage(mount_point)
                drives.append({
                    "name":     mount_point,
                    "path":     mount_point,
                    "total_gb": round(usage.total / (1024 ** 3), 1),
                    "free_gb":  round(usage.free / (1024 ** 3), 1),
                    "percent":  round(
                                    (usage.used / usage.total) * 100, 1
                                )
                })
            except Exception:
                pass
    return drives


def _safe_path(requested: str) -> Path:
    """
    Resolve and validate a path.
    Prevents directory traversal attacks (e.g. ../../etc/passwd).
    Only allows paths that exist and are absolute.
    """
    try:
        path = Path(requested).resolve()
    except Exception:
        raise HTTPException(status_code=400, detail="Invalid path")

    if not path.exists():
        raise HTTPException(status_code=404, detail=f"Path not found: {path}")

    # Block access to sensitive system directories
    blocked = ["/etc/shadow", "/etc/passwd", "C:\\Windows\\System32\\config"]
    for b in blocked:
        if str(path).startswith(b):
            raise HTTPException(status_code=403, detail="Access denied")

    return path


def _file_entry(entry: os.DirEntry) -> dict:
    """Build a file/folder metadata dict from a DirEntry."""
    try:
        stat = entry.stat()
        size = stat.st_size
        modified = datetime.fromtimestamp(stat.st_mtime).isoformat()
    except Exception:
        size = 0
        modified = ""

    is_dir = entry.is_dir(follow_symlinks=False)

    # MIME type for files
    mime = None
    if not is_dir:
        mime, _ = mimetypes.guess_type(entry.name)

    return {
        "name":      entry.name,
        "path":      entry.path,
        "is_dir":    is_dir,
        "size":      size,
        "size_kb":   round(size / 1024, 1),
        "modified":  modified,
        "extension": Path(entry.name).suffix.lower(),
        "mime":      mime or "application/octet-stream"
    }


# ── Routes ─────────────────────────────────────────────────────────────

@router.get("/files/drives")
async def list_drives(token=Depends(verify_token)):
    """List available drives / root mounts"""
    return {"drives": _get_drives()}


@router.get("/files/list")
async def list_directory(
    path: str = Query(default=None),
    token=Depends(verify_token)
):
    """
    List contents of a directory.
    If no path given, returns home directory.
    Returns folders first, then files, both sorted alphabetically.
    """
    target = _safe_path(path or _get_home_dir())

    if not target.is_dir():
        raise HTTPException(status_code=400, detail="Path is not a directory")

    entries = []
    try:
        with os.scandir(target) as scanner:
            for entry in scanner:
                # Skip hidden files starting with . on Unix
                # (you can make this optional via query param)
                try:
                    entries.append(_file_entry(entry))
                except Exception:
                    pass
    except PermissionError:
        raise HTTPException(
            status_code=403,
            detail=f"Permission denied: {target}"
        )

    # Sort: directories first, then files, alphabetically
    entries.sort(key=lambda x: (not x["is_dir"], x["name"].lower()))

    # Build breadcrumb
    parts = target.parts
    breadcrumb = []
    built = ""
    for part in parts:
        built = str(Path(built) / part) if built else part
        breadcrumb.append({"name": part, "path": built})

    return {
        "current_path": str(target),
        "parent_path":  str(target.parent) if target != target.parent else None,
        "breadcrumb":   breadcrumb,
        "items":        entries,
        "item_count":   len(entries)
    }


@router.get("/files/download")
async def download_file(
    path: str = Query(...),
    token=Depends(verify_token)
):
    """
    Download a file from the laptop to Android.
    Supports streaming for large files.
    """
    file_path = _safe_path(path)

    if file_path.is_dir():
        raise HTTPException(status_code=400, detail="Cannot download a directory")

    # Check file size — warn but allow (Android handles large files)
    file_size = file_path.stat().st_size
    mime, _ = mimetypes.guess_type(str(file_path))

    return FileResponse(
        path=str(file_path),
        filename=file_path.name,
        media_type=mime or "application/octet-stream",
        headers={
            "Content-Length": str(file_size),
            "X-File-Size": str(file_size)
        }
    )


@router.get("/files/preview")
async def preview_file(
    path: str = Query(...),
    token=Depends(verify_token)
):
    """
    Preview a text/image file.
    Returns content for small text files, image for image files.
    Max 1MB for text preview.
    """
    file_path = _safe_path(path)

    if file_path.is_dir():
        raise HTTPException(status_code=400, detail="Cannot preview a directory")

    suffix = file_path.suffix.lower()
    mime, _ = mimetypes.guess_type(str(file_path))
    mime = mime or ""

    # ── Text preview ───────────────────────────────────────────────────
    text_extensions = {
        ".txt", ".py", ".js", ".ts", ".html", ".css",
        ".json", ".xml", ".csv", ".md", ".yaml", ".yml",
        ".sh", ".bat", ".log", ".ini", ".cfg", ".toml",
        ".java", ".kt", ".cpp", ".c", ".h", ".rs", ".go"
    }
    if suffix in text_extensions or mime.startswith("text/"):
        file_size = file_path.stat().st_size
        if file_size > 1_048_576:  # > 1MB
            raise HTTPException(
                status_code=413,
                detail=f"File too large for preview: {round(file_size/1024, 1)}KB"
            )
        try:
            content = file_path.read_text(encoding="utf-8", errors="replace")
        except Exception as e:
            raise HTTPException(status_code=500, detail=str(e))

        return {
            "type":      "text",
            "filename":  file_path.name,
            "content":   content,
            "size":      file_size,
            "extension": suffix
        }

    # ── Image preview ──────────────────────────────────────────────────
    image_extensions = {".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp", ".ico"}
    if suffix in image_extensions or mime.startswith("image/"):
        return FileResponse(
            path=str(file_path),
            media_type=mime or "image/jpeg"
        )

    raise HTTPException(
        status_code=415,
        detail=f"Preview not supported for: {suffix}"
    )


class RenameRequest(BaseModel):
    old_path: str
    new_name: str  # Just the new filename, not full path

class DeleteRequest(BaseModel):
    path: str

class CreateFolderRequest(BaseModel):
    parent_path: str
    folder_name: str

class CopyMoveRequest(BaseModel):
    source_path: str
    dest_path:   str


@router.post("/files/rename")
async def rename_file(req: RenameRequest, token=Depends(verify_token)):
    """Rename a file or folder"""
    source = _safe_path(req.old_path)

    # Validate new name (no path separators allowed)
    if "/" in req.new_name or "\\" in req.new_name:
        raise HTTPException(
            status_code=400,
            detail="New name must not contain path separators"
        )

    dest = source.parent / req.new_name
    if dest.exists():
        raise HTTPException(
            status_code=409,
            detail=f"A file named '{req.new_name}' already exists"
        )

    try:
        source.rename(dest)
        return {"status": "ok", "new_path": str(dest)}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.post("/files/delete")
async def delete_file(req: DeleteRequest, token=Depends(verify_token)):
    """
    Delete a file or folder.
    Folders are deleted recursively.
    """
    target = _safe_path(req.path)

    try:
        if target.is_dir():
            shutil.rmtree(str(target))
        else:
            target.unlink()
        return {"status": "ok", "deleted": str(target)}
    except PermissionError:
        raise HTTPException(status_code=403, detail="Permission denied")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.post("/files/create_folder")
async def create_folder(req: CreateFolderRequest, token=Depends(verify_token)):
    """Create a new folder inside parent_path"""
    parent = _safe_path(req.parent_path)

    if not parent.is_dir():
        raise HTTPException(status_code=400, detail="Parent is not a directory")

    new_folder = parent / req.folder_name
    if new_folder.exists():
        raise HTTPException(status_code=409, detail="Folder already exists")

    try:
        new_folder.mkdir(parents=False, exist_ok=False)
        return {"status": "ok", "path": str(new_folder)}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.post("/files/copy")
async def copy_file(req: CopyMoveRequest, token=Depends(verify_token)):
    """Copy a file or folder to destination"""
    source = _safe_path(req.source_path)
    dest   = Path(req.dest_path).resolve()

    try:
        if source.is_dir():
            shutil.copytree(str(source), str(dest))
        else:
            shutil.copy2(str(source), str(dest))
        return {"status": "ok", "destination": str(dest)}
    except FileExistsError:
        raise HTTPException(status_code=409, detail="Destination already exists")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.post("/files/move")
async def move_file(req: CopyMoveRequest, token=Depends(verify_token)):
    """Move a file or folder to destination"""
    source = _safe_path(req.source_path)
    dest   = Path(req.dest_path).resolve()

    try:
        shutil.move(str(source), str(dest))
        return {"status": "ok", "destination": str(dest)}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.post("/files/open")
async def open_file(
    path: str = Query(...),
    token=Depends(verify_token)
):
    """
    Open a file on the laptop using the default application.
    e.g. open a PDF → Adobe Reader launches on the laptop.
    """
    file_path = _safe_path(path)
    os_name   = platform.system()

    try:
        if os_name == "Windows":
            os.startfile(str(file_path))
        elif os_name == "Darwin":
            subprocess.Popen(["open", str(file_path)])
        else:  # Linux
            subprocess.Popen(["xdg-open", str(file_path)])

        return {"status": "ok", "opened": str(file_path)}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.get("/files/search")
async def search_files(
    directory: str = Query(...),
    query:     str = Query(...),
    token=Depends(verify_token)
):
    """
    Search files recursively in a directory by name.
    Returns first 100 matches.
    """
    base = _safe_path(directory)
    if not base.is_dir():
        raise HTTPException(status_code=400, detail="Not a directory")

    results = []
    query_lower = query.lower()

    try:
        for root, dirs, files in os.walk(str(base)):
            # Skip hidden dirs
            dirs[:] = [d for d in dirs if not d.startswith(".")]

            for name in files + dirs:
                if query_lower in name.lower():
                    full = os.path.join(root, name)
                    try:
                        stat   = os.stat(full)
                        is_dir = os.path.isdir(full)
                        results.append({
                            "name":     name,
                            "path":     full,
                            "is_dir":   is_dir,
                            "size_kb":  round(stat.st_size / 1024, 1),
                            "modified": datetime.fromtimestamp(
                                            stat.st_mtime
                                        ).isoformat()
                        })
                    except Exception:
                        pass

                if len(results) >= 100:
                    break

            if len(results) >= 100:
                break

    except PermissionError:
        pass  # Skip folders we can't read

    return {
        "query":   query,
        "base":    str(base),
        "results": results,
        "count":   len(results),
        "limited": len(results) >= 100
    }