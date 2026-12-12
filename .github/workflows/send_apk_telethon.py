"""Upload the built APK to the Telegram channel over MTProto (Telethon).

The plain Bot API (api.telegram.org) refuses uploads over 50 MB, and the APK is
much bigger than that, so the file goes through MTProto instead. Logging in as
the bot only needs the bot token plus any valid api_id/api_hash pair.
"""
import asyncio
import os

from telethon import TelegramClient

API_ID = int(os.environ["TELEGRAM_API_ID"])
API_HASH = os.environ["TELEGRAM_API_HASH"]
BOT_TOKEN = os.environ["TELEGRAM_BOT_TOKEN"]
CHAT = os.environ["TELEGRAM_CHAT_ID"]
APK = os.environ.get("APK_ASSET", "app-release.apk")
CAPTION = open("/tmp/caption.txt", encoding="utf-8").read()


async def main() -> None:
    client = TelegramClient("bot_session", API_ID, API_HASH)
    await client.start(bot_token=BOT_TOKEN)
    try:
        message = await client.send_file(
            CHAT, APK, caption=CAPTION, force_document=True, part_size_kb=512
        )
        print(f"Uploaded {APK} to {CHAT} as message {message.id}")
    finally:
        await client.disconnect()


asyncio.run(main())
