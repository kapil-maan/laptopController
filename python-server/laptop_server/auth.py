# auth.py
from fastapi import HTTPException, Header
from config import AUTH_TOKEN

def verify_token(authorization: str = Header(...)):
    """Verify Bearer token from Android app"""
    if not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Invalid auth format")
    
    token = authorization.split(" ")[1]
    if token != AUTH_TOKEN:
        raise HTTPException(status_code=403, detail="Invalid token")
    
    return token