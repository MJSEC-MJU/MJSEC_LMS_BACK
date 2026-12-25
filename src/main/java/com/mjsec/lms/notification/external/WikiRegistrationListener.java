package com.mjsec.lms.notification.external;

import com.mjsec.lms.user.event.RegistrationApproved;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class WikiRegistrationListener {

    private final WikiService wikiService;

    // LMS 승인이 확정된 경우에만 시도한다. 위키 장애가 승인 결과를 바꾸지 않는다.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRegistrationApproved(RegistrationApproved event) {
        try {
            String password = wikiService.extractPasswordFromEmail(event.email());
            if (!wikiService.createWikiUser(event.email(), event.name(), password)) {
                log.warn("Wiki account creation failed after registration approval");
            }
        } catch (RuntimeException ex) {
            log.error("Wiki account creation failed after registration approval: {}", ex.getClass().getSimpleName());
        }
    }
}
