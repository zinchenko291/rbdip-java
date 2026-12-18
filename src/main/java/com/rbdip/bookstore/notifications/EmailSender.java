package com.rbdip.bookstore.notifications;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailSender.class);

    public void sendConfirmationEmail(String customerName, Long orderId, BigDecimal total) {
        // В учебном проекте отправка письма эмулируется записью в журнал.
        LOGGER.info("[email] Dear {}, your order #{} for {} has been placed.", customerName, orderId, total);
    }
}
