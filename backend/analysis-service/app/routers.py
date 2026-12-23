from fastapi import APIRouter, HTTPException, status

from app import repository
from app.models import Analysis, AnalysisCreate

router = APIRouter(prefix="/api/analyses", tags=["Analyses"])


@router.get("/hello")
async def hello() -> dict:
    return {"message": "analysis-service (Python) is running"}


@router.post("", response_model=Analysis, status_code=status.HTTP_201_CREATED)
async def create(data: AnalysisCreate) -> Analysis:
    return await repository.insert(data)


@router.get("", response_model=list[Analysis])
async def find_all(recordingId: int | None = None) -> list[Analysis]:
    return await repository.find_all(recordingId)


@router.get("/{analysis_id}", response_model=Analysis)
async def find_by_id(analysis_id: str) -> Analysis:
    analysis = await repository.find_by_id(analysis_id)
    if analysis is None:
        raise HTTPException(status_code=404, detail="Analysis not found")
    return analysis
