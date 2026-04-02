# routers/screen.py  (updated to use utils/screen_capture.py)
import asyncio
import time
from fastapi import APIRouter, Query, HTTPException
from fastapi.responses import StreamingResponse

from config import SCREEN_FPS, SCREEN_QUALITY, AUTH_TOKEN
from utils.screen_capture import get_capture_instance

router = APIRouter()


async def _mjpeg_generator(quality: int, scale: float):
    """Async generator yielding MJPEG frames"""
    capture       = get_capture_instance()
    frame_interval = 1.0 / SCREEN_FPS

    while True:
        start = time.monotonic()

        try:
            jpeg_bytes = capture.capture_to_jpeg(
                quality=quality,
                scale=scale
            )
            yield (
                b"--frame\r\n"
                b"Content-Type: image/jpeg\r\n\r\n"
                + jpeg_bytes +
                b"\r\n"
            )
        except Exception as e:
            print(f"[Screen] Frame error: {e}")
            break

        elapsed    = time.monotonic() - start
        sleep_time = max(0.0, frame_interval - elapsed)
        await asyncio.sleep(sleep_time)


@router.get("/screen/stream")
async def screen_stream(
    token:   str   = Query(...),
    quality: int   = Query(default=60,  ge=10, le=95),
    scale:   float = Query(default=0.5, ge=0.1, le=1.0)
):
    if token != AUTH_TOKEN:
        raise HTTPException(status_code=403, detail="Invalid token")

    return StreamingResponse(
        _mjpeg_generator(quality, scale),
        media_type="multipart/x-mixed-replace; boundary=frame"
    )


@router.get("/screen/screenshot")
async def screenshot(
    token:   str   = Query(...),
    quality: int   = Query(default=85),
    scale:   float = Query(default=0.7)
):
    if token != AUTH_TOKEN:
        raise HTTPException(status_code=403, detail="Invalid token")

    capture    = get_capture_instance()
    jpeg_bytes = capture.capture_to_jpeg(quality=quality, scale=scale)

    import io
    return StreamingResponse(
        io.BytesIO(jpeg_bytes),
        media_type="image/jpeg",
        headers={"Content-Length": str(len(jpeg_bytes))}
    )


@router.get("/screen/resolution")
async def get_resolution(token: str = Query(...)):
    if token != AUTH_TOKEN:
        raise HTTPException(status_code=403, detail="Invalid token")

    capture = get_capture_instance()
    return capture.get_resolution()


@router.get("/screen/monitors")
async def get_monitors(token: str = Query(...)):
    if token != AUTH_TOKEN:
        raise HTTPException(status_code=403, detail="Invalid token")

    capture = get_capture_instance()
    return {
        "count":    capture.get_monitor_count(),
        "monitors": capture.get_all_monitors()
    }