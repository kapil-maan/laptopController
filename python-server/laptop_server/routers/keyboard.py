# routers/keyboard.py
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
import pyautogui
from auth import verify_token
from typing import List

router = APIRouter()

class TypeRequest(BaseModel):
    text: str

class KeyRequest(BaseModel):
    key: str  # e.g., "enter", "backspace", "escape"

class HotkeyRequest(BaseModel):
    keys: List[str]  # e.g., ["ctrl", "c"]

@router.post("/keyboard/type")
async def type_text(req: TypeRequest, token=Depends(verify_token)):
    """Type a string of text (ASCII only - fast)"""
    try:
        pyautogui.typewrite(req.text, interval=0.02)
        return {"status": "ok"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@router.post("/keyboard/key")
async def press_key(req: KeyRequest, token=Depends(verify_token)):
    """Press a single key"""
    try:
        pyautogui.press(req.key)
        return {"status": "ok"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@router.post("/keyboard/hotkey")
async def press_hotkey(req: HotkeyRequest, token=Depends(verify_token)):
    """
    Press key combination like Ctrl+C, Ctrl+Alt+Del
    keys: ["ctrl", "c"]
    """
    try:
        pyautogui.hotkey(*req.keys)
        return {"status": "ok"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@router.post("/keyboard/type_unicode")
async def type_unicode(req: TypeRequest, token=Depends(verify_token)):
    """Type text including unicode/non-ASCII chars using clipboard paste"""
    try:
        import pyperclip
        # Fix: do NOT select-all before pasting — that would destroy existing content
        pyperclip.copy(req.text)
        pyautogui.hotkey('ctrl', 'v')
        return {"status": "ok"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))
