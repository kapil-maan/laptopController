# routers/media.py
from fastapi import APIRouter, Depends
from pydantic import BaseModel
import pyautogui
from auth import verify_token

router = APIRouter()

class VolumeRequest(BaseModel):
    level: int  # 0-100

class BrightnessRequest(BaseModel):
    level: int  # 0-100

@router.post("/media/play_pause")
async def play_pause(token=Depends(verify_token)):
    pyautogui.press('playpause')
    return {"status": "ok"}

@router.post("/media/next")
async def next_track(token=Depends(verify_token)):
    pyautogui.press('nexttrack')
    return {"status": "ok"}

@router.post("/media/prev")
async def prev_track(token=Depends(verify_token)):
    pyautogui.press('prevtrack')
    return {"status": "ok"}

@router.post("/media/volume_up")
async def volume_up(token=Depends(verify_token)):
    pyautogui.press('volumeup')
    return {"status": "ok"}

@router.post("/media/volume_down")
async def volume_down(token=Depends(verify_token)):
    pyautogui.press('volumedown')
    return {"status": "ok"}

@router.post("/media/mute")
async def mute(token=Depends(verify_token)):
    pyautogui.press('volumemute')
    return {"status": "ok"}

@router.post("/media/volume_set")
async def set_volume(req: VolumeRequest, token=Depends(verify_token)):
    """Set exact volume level (Windows only via nircmd, or platform-specific)"""
    import platform
    os_name = platform.system()
    level = max(0, min(100, req.level))
    
    if os_name == "Windows":
        import subprocess
        # Using PowerShell for volume control
        ps_script = f"""
        $obj = New-Object -ComObject WScript.Shell
        $currentVol = [Math]::Round($level/2)
        """
        # Alternative: use pycaw on Windows for exact volume
        try:
            from ctypes import cast, POINTER
            from comtypes import CLSCTX_ALL
            from pycaw.pycaw import AudioUtilities, IAudioEndpointVolume
            devices = AudioUtilities.GetSpeakers()
            interface = devices.Activate(IAudioEndpointVolume._iid_, 
                                        CLSCTX_ALL, None)
            volume = cast(interface, POINTER(IAudioEndpointVolume))
            volume.SetMasterVolumeLevelScalar(level / 100.0, None)
        except ImportError:
            pass
    return {"status": "ok", "level": level}