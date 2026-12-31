"""Test local. Crée une analyse temporaire et supprime uniquement celle-ci."""
import re
from uuid import uuid4

import httpx

BASE = "http://localhost:8089/analysis"


def check(response, expected):
    print(response.request.method, response.request.url.path, response.status_code)
    if response.status_code != expected:
        raise SystemExit(f"Code attendu {expected}. Test interrompu.")


def main():
    marker = "test-crud-" + uuid4().hex
    with httpx.Client(base_url=BASE, timeout=15, trust_env=False) as client:
        spec = client.get("/v3/api-docs")
        check(spec, 200)
        operations = spec.json()["paths"].get("/api/analyses/{analysis_id}", {})
        if not {"patch", "delete", "get"}.issubset(operations):
            raise SystemExit("Routes manquantes. Vérifier le redémarrage et la Gateway.")
        created = client.post("/api/analyses", json={
            "recordingId": 2, "userId": marker, "simulationId": None,
            "criterionScores": [{"critere": "fluency", "score": 70}]
        })
        check(created, 201)
        oid = created.json().get("id")
        if not isinstance(oid, str) or not re.fullmatch("[0-9a-fA-F]{24}", oid):
            raise SystemExit("Identifiant inattendu. Aucune modification.")
        path = "/api/analyses/" + oid
        print("Analyse temporaire", oid)

        def verify(score):
            response = client.get(path)
            check(response, 200)
            data = response.json()
            if (data.get("id") != oid or data.get("userId") != marker
                    or data.get("simulationId") is not None or data.get("recordingId") != 2
                    or data.get("criterionScores") != [{"critere":"fluency", "score":score}]):
                raise SystemExit("Contenu inattendu. Aucune autre écriture.")

        verify(70)
        check(client.patch(path, json={"criterionScores":[{"critere":"fluency","score":101}]}), 422)
        verify(70)
        check(client.patch(path, json={"criterionScores":[{"critere":"fluency","score":85}]}), 200)
        verify(85)
        check(client.delete(path), 204)
        check(client.get(path), 404)
        print("CRUD Analysis validé via la Gateway.")


if __name__ == "__main__":
    main()
