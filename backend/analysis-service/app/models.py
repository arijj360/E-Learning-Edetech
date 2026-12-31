from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field


class Phoneme(BaseModel):
    model_config = ConfigDict(extra="allow")


class CriterionScore(BaseModel):
    critere: str | None = None
    score: float | None = None


class IntonationCurve(BaseModel):
    points: list[float] = Field(default_factory=list)


class Pause(BaseModel):
    debut: float | None = None
    dureeMs: int | None = None


class WordResult(BaseModel):
    mot: str | None = None
    debut: float | None = None
    scorePronoc: float | None = None
    phonemes: list[Phoneme] = Field(default_factory=list)


class AnalysisCreate(BaseModel):
    # accepte les anciens userId numeriques deja en base
    model_config = ConfigDict(coerce_numbers_to_str=True)

    recordingId: int
    simulationId: int | None = None
    userId: str
    date: datetime | None = None
    criterionScores: list[CriterionScore] = Field(default_factory=list)
    mots: list[WordResult] = Field(default_factory=list)
    pauses: list[Pause] = Field(default_factory=list)
    intonation: IntonationCurve | None = None


class Analysis(AnalysisCreate):
    id: str