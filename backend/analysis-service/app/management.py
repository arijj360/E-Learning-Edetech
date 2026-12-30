"""Modification et suppression des analyses sans simulation."""
from typing import Annotated

from bson import ObjectId
from fastapi import APIRouter, HTTPException, Path, Response
from pydantic import BaseModel, ConfigDict, Field, FiniteFloat, model_validator
from pymongo import ReturnDocument
from pymongo.errors import PyMongoError

from app.database import get_db
from app.models import Analysis
from app.repository import COLLECTION, _to_model

router = APIRouter(prefix="/api/analyses", tags=["Gestion des analyses"])
AnalysisId = Annotated[str, Path(pattern=r"^[0-9a-fA-F]{24}$", description="Identifiant MongoDB de l'analyse")]


class ScoreUpdate(BaseModel):
    model_config = ConfigDict(extra="forbid", str_strip_whitespace=True)
    critere: str = Field(min_length=1, max_length=100)
    score: FiniteFloat = Field(ge=0, le=100, strict=True)


class AnalysisPatch(BaseModel):
    model_config = ConfigDict(extra="forbid")
    criterionScores: list[ScoreUpdate] = Field(
        min_length=1, description="Remplace toute la liste des notes. Conserver les critères souhaités."
    )

    @model_validator(mode="after")
    def unique_names(self):
        names = [item.critere.casefold() for item in self.criterionScores]
        if len(names) != len(set(names)):
            raise ValueError("Critère en double")
        return self


class ErrorBody(BaseModel):
    detail: str


ERRORS = {
    404: {"model": ErrorBody, "description": "Analyse introuvable"},
    409: {"model": ErrorBody, "description": "Analyse liée à une simulation"},
    503: {"model": ErrorBody, "description": "MongoDB indisponible"},
}


async def _explain_failure(collection, oid: ObjectId):
    if await collection.find_one({"_id": oid}, {"_id": 1}) is None:
        raise HTTPException(404, "Analyse introuvable")
    raise HTTPException(409, "Analyse liée à une simulation, opération refusée")


@router.patch("/{analysis_id}", response_model=Analysis, responses=ERRORS,
              summary="Remplacer les notes d'une analyse sans simulation")
async def update_analysis(analysis_id: AnalysisId, data: AnalysisPatch) -> Analysis:
    oid = ObjectId(analysis_id)
    try:
        collection = get_db()[COLLECTION]
        doc = await collection.find_one_and_update(
            {"_id": oid, "simulationId": None},
            {"$set": data.model_dump()},
            return_document=ReturnDocument.AFTER,
        )
        if doc is None:
            await _explain_failure(collection, oid)
        return _to_model(doc)
    except PyMongoError as exc:
        raise HTTPException(503, "MongoDB indisponible") from exc


@router.delete("/{analysis_id}", status_code=204, response_class=Response,
               responses=ERRORS, summary="Supprimer une analyse sans simulation")
async def delete_analysis(analysis_id: AnalysisId) -> Response:
    oid = ObjectId(analysis_id)
    try:
        collection = get_db()[COLLECTION]
        result = await collection.delete_one({"_id": oid, "simulationId": None})
        if not result.deleted_count:
            await _explain_failure(collection, oid)
        return Response(status_code=204)
    except PyMongoError as exc:
        raise HTTPException(503, "MongoDB indisponible") from exc
