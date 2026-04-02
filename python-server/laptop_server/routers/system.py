# routers/system.py
import platform
import subprocess
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from auth import verify_token
from utils.system_info import (
    get_quick_stats,
    get_full_system_info,
    get_top_processes,
    kill_process
)

router = APIRouter()


@router.get("/system/info")
async def quick_info(token=Depends(verify_token)):
    """Fast stats for dashboard polling"""
    return get_quick_stats()


@router.get("/system/info/full")
async def full_info(token=Depends(verify_token)):
    """Complete system info — CPU brand, all disks, network, uptime"""
    return get_full_system_info()


@router.get("/system/processes")
async def processes(
    limit: int = 20,
    token=Depends(verify_token)
):
    procs = get_top_processes(limit=limit)
    return {"processes": procs, "count": len(procs)}


@router.post("/system/kill/{pid}")
async def kill(pid: int, token=Depends(verify_token)):
    result = kill_process(pid)
    if not result["success"]:
        raise HTTPException(status_code=400, detail=result["error"])
    return result


@router.post("/system/shutdown")
async def shutdown(token=Depends(verify_token)):
    os_name = platform.system()
    if os_name == "Windows":
        subprocess.Popen(["shutdown", "/s", "/t", "5"])
    elif os_name == "Darwin":
        subprocess.Popen(["osascript", "-e",
                         'tell app "System Events" to shut down'])
    else:
        subprocess.Popen(["shutdown", "-h", "+0"])
    return {"status": "shutting_down"}


@router.post("/system/restart")
async def restart(token=Depends(verify_token)):
    os_name = platform.system()
    if os_name == "Windows":
        subprocess.Popen(["shutdown", "/r", "/t", "5"])
    elif os_name == "Darwin":
        subprocess.Popen(["osascript", "-e",
                         'tell app "System Events" to restart'])
    else:
        subprocess.Popen(["reboot"])
    return {"status": "restarting"}


@router.post("/system/sleep")
async def sleep(token=Depends(verify_token)):
    os_name = platform.system()
    if os_name == "Windows":
        subprocess.Popen([
            "rundll32.exe", "powrprof.dll,SetSuspendState", "0,1,0"
        ])
    elif os_name == "Darwin":
        subprocess.Popen(["pmset", "sleepnow"])
    else:
        subprocess.Popen(["systemctl", "suspend"])
    return {"status": "sleeping"}


@router.post("/system/lock")
async def lock(token=Depends(verify_token)):
    os_name = platform.system()
    if os_name == "Windows":
        subprocess.Popen(["rundll32.exe", "user32.dll,LockWorkStation"])
    elif os_name == "Darwin":
        subprocess.Popen([
            "/System/Library/CoreServices/Menu Extras/User.menu"
            "/Contents/Resources/CGSession", "-suspend"
        ])
    else:
        subprocess.Popen(["loginctl", "lock-session"])
    return {"status": "locked"}


class CommandRequest(BaseModel):
    command: str


@router.post("/system/run")
async def run_command(req: CommandRequest, token=Depends(verify_token)):
    try:
        result = subprocess.run(
            req.command,
            shell=True,
            capture_output=True,
            text=True,
            timeout=10
        )
        return {
            "stdout":     result.stdout,
            "stderr":     result.stderr,
            "returncode": result.returncode
        }
    except subprocess.TimeoutExpired:
        raise HTTPException(status_code=408, detail="Command timed out")
