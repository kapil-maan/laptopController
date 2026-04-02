# routers/mouse.py
from fastapi import APIRouter, WebSocket, WebSocketDisconnect
import pyautogui
import json
import asyncio

router = APIRouter()

# Disable pyautogui failsafe for smoother control
pyautogui.FAILSAFE = False
pyautogui.PAUSE = 0  # Remove default delay for real-time feel

@router.websocket("/ws/mouse")
async def mouse_websocket(websocket: WebSocket):
    """
    Real-time mouse control via WebSocket.
    Android sends JSON messages like:
    {"type": "move", "dx": 5, "dy": 3}
    {"type": "click", "button": "left"}
    {"type": "scroll", "dy": -3}
    {"type": "drag_start"}
    {"type": "drag_end"}
    """
    await websocket.accept()
    
    # Verify token from query param
    token = websocket.query_params.get("token")
    from config import AUTH_TOKEN
    if token != AUTH_TOKEN:
        await websocket.close(code=4001)
        return

    is_dragging = False

    try:
        while True:
            data = await websocket.receive_text()
            event = json.loads(data)
            event_type = event.get("type")

            if event_type == "move":
                dx = event.get("dx", 0)
                dy = event.get("dy", 0)
                current_x, current_y = pyautogui.position()
                new_x = max(0, current_x + dx)
                new_y = max(0, current_y + dy)
                if is_dragging:
                    pyautogui.dragTo(new_x, new_y, duration=0, button='left')
                else:
                    pyautogui.moveTo(new_x, new_y, duration=0)

            elif event_type == "click":
                button = event.get("button", "left")
                pyautogui.click(button=button)

            elif event_type == "double_click":
                pyautogui.doubleClick()

            elif event_type == "right_click":
                pyautogui.rightClick()

            elif event_type == "scroll":
                dy = event.get("dy", 0)
                pyautogui.scroll(dy)

            elif event_type == "drag_start":
                is_dragging = True
                pyautogui.mouseDown(button='left')

            elif event_type == "drag_end":
                is_dragging = False
                pyautogui.mouseUp(button='left')

            elif event_type == "move_to":
                # Absolute positioning (for screen view touch)
                x = event.get("x", 0)
                y = event.get("y", 0)
                pyautogui.moveTo(x, y, duration=0)

    except WebSocketDisconnect:
        if is_dragging:
            pyautogui.mouseUp(button='left')
        print("Mouse WebSocket disconnected")
    except Exception as e:
        print(f"Mouse error: {e}")