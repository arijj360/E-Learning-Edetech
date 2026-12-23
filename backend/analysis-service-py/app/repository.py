from datetime import datetime

from bson import ObjectId
from bson.errors import InvalidId

from app.database import get_db
from app.models import Analysis, AnalysisCreate

COLLECTION = "analyses"


def _to_model(doc: dict) -> Analysis:
    doc["id"] = str(doc.pop("_id"))
    doc.pop("_class", None)  # champ ajouté par Spring Data
    return Analysis(**doc)


async def insert(data: AnalysisCreate) -> Analysis:
    doc = data.model_dump()
    if doc["date"] is None:
        doc["date"] = datetime.now()
    await get_db()[COLLECTION].insert_one(doc)  # ajoute doc["_id"]
    return _to_model(doc)


async def find_by_id(analysis_id: str) -> Analysis | None:
    try:
        oid = ObjectId(analysis_id)
    except InvalidId:
        return None
    doc = await get_db()[COLLECTION].find_one({"_id": oid})
    return _to_model(doc) if doc else None


async def find_all(recording_id: int | None = None) -> list[Analysis]:
    query = {"recordingId": recording_id} if recording_id is not None else {}
    cursor = get_db()[COLLECTION].find(query)
    return [_to_model(doc) async for doc in cursor]
