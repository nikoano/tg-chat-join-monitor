package ru.nikoano;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.longpolling.util.DefaultGetUpdatesGenerator;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.TelegramUrl;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.ChatJoinRequest;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import static org.apache.commons.lang3.StringUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isNotEmpty;
import static org.springframework.util.StringUtils.hasText;

@Slf4j
@Component
@RequiredArgsConstructor
public class Bot implements LongPollingSingleThreadUpdateConsumer, InitializingBean {
	private final TelegramBotsLongPollingApplication telegramBotsLongPollingApplication;
	private final TelegramClient telegramClient;
	@Value("${bot.token}")
	private String botToken;

	@Value("${admins.id}")
	private String[] adminsId;

	@Override
	public void consume(Update update) {
		if (!update.hasChatJoinRequest()) {
			return;
		}
		ChatJoinRequest chatJoinRequest = update.getChatJoinRequest();

		String chat = getChat(chatJoinRequest);
		String name = getUsername(chatJoinRequest);
		String text = "Заявка на вступление в %s от %s".formatted(chat, name);

		for (String adminId : adminsId) {
			try {
				telegramClient.execute(SendMessage.builder()
						.text(text)
						.chatId(adminId)
						.build());
			} catch (TelegramApiException e) {
				log.error("telegram api exception", e);
			}
		}
	}

	private String getUsername(ChatJoinRequest chatJoinRequest) {
		User user = chatJoinRequest.getUser();
		String lastName = user.getLastName();
		String firstName = user.getFirstName();
		String userName = user.getUserName();

		if (isNotEmpty(userName)) {
			return "t.me/" + userName;
		} else {
			if (isEmpty(lastName)) {
				return firstName;
			} else {
				return firstName + " " + lastName;
			}
		}
	}

	private String getChat(ChatJoinRequest chatJoinRequest) {
		if (hasText(chatJoinRequest.getChat().getUserName())) {
			return chatJoinRequest.getChat().getUserName();
		} else {
			return "t.me/c/" + chatJoinRequest.getChat().getId();
		}
	}

	@Override
	public void afterPropertiesSet() throws Exception {
		telegramBotsLongPollingApplication.registerBot(botToken, () -> TelegramUrl.DEFAULT_URL, new DefaultGetUpdatesGenerator(), this);
	}
}
