import json
import logging
import uuid

import aio_pika
from aio_pika.abc import AbstractIncomingMessage, AbstractRobustConnection

from app import pipeline
from app.config import settings

logger = logging.getLogger("analysis.consumer")


async def start_consumer() -> AbstractRobustConnection:
    connection = await aio_pika.connect_robust(settings.rabbitmq_url)
    channel = await connection.channel(publisher_confirms=True, on_return_raises=True)
    await channel.set_qos(prefetch_count=1)

    exchange = await channel.declare_exchange(
        settings.rabbitmq_exchange, aio_pika.ExchangeType.TOPIC, durable=True
    )
    queue = await channel.declare_queue(settings.rabbitmq_queue, durable=True)
    await queue.bind(exchange, routing_key=settings.rabbitmq_routing_key)
    # Les messages en echec sont gardes ici au lieu d'etre perdus
    failed = await channel.declare_queue(f"{settings.rabbitmq_queue}.failed", durable=True)

    async def handle(message: AbstractIncomingMessage) -> None:
        async with message.process(requeue=True):
            try:
                event = json.loads(message.body)
                logger.info("SimulationFinished id=%s", event.get("simulationId"))
                for analysis in await pipeline.analyze(event):
                    completed = {
                        "eventId": str(uuid.uuid4()),
                        "analysisId": analysis.id,
                        "simulationId": analysis.simulationId,
                        "recordingId": analysis.recordingId,
                        "userId": analysis.userId,
                        "level": event.get("level"),
                        "language": event.get("language"),
                        "criterionScores": [c.model_dump() for c in analysis.criterionScores],
                    }
                    await pipeline.mark_analyzed(analysis.recordingId)
                    await exchange.publish(
                        aio_pika.Message(
                            json.dumps(completed).encode(),
                            content_type="application/json",
                            delivery_mode=aio_pika.DeliveryMode.PERSISTENT,
                        ),
                        routing_key=settings.rabbitmq_completed_key,
                        mandatory=True,
                    )
                    logger.info("AnalysisCompleted recording=%s", analysis.recordingId)
            except Exception:
                logger.exception("Analyse impossible, message deplace dans %s", failed.name)
                await channel.default_exchange.publish(
                    aio_pika.Message(message.body, delivery_mode=aio_pika.DeliveryMode.PERSISTENT),
                    routing_key=failed.name,
                )

    await queue.consume(handle)
    logger.info("Listening on %s (exchange=%s)", queue.name, settings.rabbitmq_exchange)
    return connection