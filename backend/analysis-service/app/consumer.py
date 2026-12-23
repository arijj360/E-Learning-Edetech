import json
import logging

import aio_pika
from aio_pika.abc import AbstractIncomingMessage, AbstractRobustConnection

from app.config import settings

logger = logging.getLogger("analysis.consumer")


async def handle_simulation_finished(message: AbstractIncomingMessage) -> None:
    # Ack automatique si tout se passe bien ; rejet sans remise en file en cas d'erreur
    async with message.process(requeue=False):
        payload = json.loads(message.body)
        print("===========================", flush=True)
        print(" EVENT SimulationFinished ", flush=True)
        print("===========================", flush=True)
        print(f"routing key : {message.routing_key}", flush=True)
        print(f"payload     : {payload}", flush=True)
        print("===========================", flush=True)


async def start_consumer() -> AbstractRobustConnection:
    connection = await aio_pika.connect_robust(settings.rabbitmq_url)
    channel = await connection.channel()
    await channel.set_qos(prefetch_count=10)

    exchange = await channel.declare_exchange(
        settings.rabbitmq_exchange, aio_pika.ExchangeType.TOPIC, durable=True
    )
    queue = await channel.declare_queue(settings.rabbitmq_queue, durable=True)
    await queue.bind(exchange, routing_key=settings.rabbitmq_routing_key)
    await queue.consume(handle_simulation_finished)

    logger.info(
        "Listening on %s (exchange=%s, key=%s)",
        settings.rabbitmq_queue,
        settings.rabbitmq_exchange,
        settings.rabbitmq_routing_key,
    )
    return connection