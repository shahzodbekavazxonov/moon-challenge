export interface InlineKeyboardButton {
  text: string;
  callback_data?: string;
  url?: string;
}

export interface ReplyKeyboardButton {
  text: string;
}

export interface ReplyMarkup {
  inline_keyboard?: InlineKeyboardButton[][];
  keyboard?: ReplyKeyboardButton[][];
  resize_keyboard?: boolean;
  is_persistent?: boolean;
}

export class TelegramClient {
  private readonly baseUrl: string;

  constructor(token: string) {
    this.baseUrl = `https://api.telegram.org/bot${token}`;
  }

  private async call(method: string, payload: Record<string, unknown>): Promise<void> {
    const res = await fetch(`${this.baseUrl}/${method}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      const body = await res.text().catch(() => "");
      console.error(
        JSON.stringify({ level: "error", scope: "telegram_api", method, status: res.status, body })
      );
    }
  }

  sendMessage(chatId: number, text: string, replyMarkup?: ReplyMarkup): Promise<void> {
    return this.call("sendMessage", {
      chat_id: chatId,
      text,
      ...(replyMarkup ? { reply_markup: replyMarkup } : {}),
    });
  }

  editMessageText(
    chatId: number,
    messageId: number,
    text: string,
    replyMarkup?: ReplyMarkup
  ): Promise<void> {
    return this.call("editMessageText", {
      chat_id: chatId,
      message_id: messageId,
      text,
      ...(replyMarkup ? { reply_markup: replyMarkup } : {}),
    });
  }

  answerCallbackQuery(callbackQueryId: string, text?: string): Promise<void> {
    return this.call("answerCallbackQuery", {
      callback_query_id: callbackQueryId,
      ...(text ? { text } : {}),
    });
  }

  async resolveChatInviteLink(chatId: number | string): Promise<string | null> {
    try {
      const chatRes = await fetch(`${this.baseUrl}/getChat`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ chat_id: chatId }),
      });
      if (chatRes.ok) {
        const data = (await chatRes.json()) as {
          ok?: boolean;
          result?: { username?: string; invite_link?: string };
        };
        if (data.result?.username) {
          return `https://t.me/${data.result.username}`;
        }
        if (data.result?.invite_link) {
          return data.result.invite_link;
        }
      }

      const expRes = await fetch(`${this.baseUrl}/exportChatInviteLink`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ chat_id: chatId }),
      });
      if (expRes.ok) {
        const expData = (await expRes.json()) as { ok?: boolean; result?: string };
        if (typeof expData.result === "string" && expData.result.startsWith("http")) {
          return expData.result;
        }
      }
    } catch (e) {
      console.error(JSON.stringify({ level: "warn", scope: "resolveChatInviteLink", error: String(e) }));
    }
    return null;
  }
}
