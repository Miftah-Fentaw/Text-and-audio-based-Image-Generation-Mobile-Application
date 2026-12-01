from fastapi import FastAPI
from config import settings

app = FastAPI(
    title="Text & Audio Image Generation API",
    debug=settings.DEBUG,
)


@app.get("/")
def read_root():
    return {
        "status": "online",
        "message": "Text & Audio Image Generation API is running",
    }
