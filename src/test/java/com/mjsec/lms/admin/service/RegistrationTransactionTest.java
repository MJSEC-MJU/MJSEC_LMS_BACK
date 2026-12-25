package com.mjsec.lms.admin.service;

import com.mjsec.lms.announcement.repository.AnnouncementRepository;
import com.mjsec.lms.assignment.repository.PlanCommentRepository;
import com.mjsec.lms.assignment.repository.PlanRepository;
import com.mjsec.lms.assignment.repository.SubmissionRepository;
import com.mjsec.lms.attendance.repository.AttendanceRepository;
import com.mjsec.lms.auth.domain.PendingUser;
import com.mjsec.lms.auth.repository.PendingUserRepository;
import com.mjsec.lms.media.service.FileService;
import com.mjsec.lms.notification.external.WikiRegistrationListener;
import com.mjsec.lms.notification.external.WikiService;
import com.mjsec.lms.studygroup.repository.GroupMemberRepository;
import com.mjsec.lms.studygroup.repository.StudyActivityRepository;
import com.mjsec.lms.studygroup.repository.StudyGroupRepository;
import com.mjsec.lms.user.repository.UserRepository;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import static org.mockito.Mockito.*;

@SpringJUnitConfig
@MockBean({UserRepository.class, StudyGroupRepository.class, PlanRepository.class,
        StudyActivityRepository.class, AttendanceRepository.class, GroupMemberRepository.class,
        SubmissionRepository.class, PlanCommentRepository.class, AnnouncementRepository.class, FileService.class})
class RegistrationTransactionTest {

    @Configuration
    @EnableTransactionManagement
    @Import({AdminService.class, WikiRegistrationListener.class})
    static class Config {
        @Bean
        DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    @Autowired AdminService admin;
    @Autowired DataSourceTransactionManager transactionManager;
    @MockBean DataSource dataSource;
    @MockBean PendingUserRepository pendingUsers;
    @MockBean WikiService wiki;

    private final Connection connection = mock(Connection.class);
    private final PendingUser pending = PendingUser.builder()
            .studentNumber(12345678L).name("테스트").email("test@example.org").build();

    @BeforeEach
    void setUp() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(pendingUsers.findByStudentNumber(pending.getStudentNumber())).thenReturn(Optional.of(pending));
        when(wiki.extractPasswordFromEmail(pending.getEmail())).thenReturn("temporary");
    }

    @Test
    void createsWikiAccountOnlyAfterCommit() throws SQLException {
        when(wiki.createWikiUser(pending.getEmail(), pending.getName(), "temporary")).thenReturn(true);
        admin.approveRegister(pending.getStudentNumber());

        var order = inOrder(pendingUsers, connection, wiki);
        order.verify(pendingUsers).delete(pending);
        order.verify(connection).commit();
        order.verify(wiki).createWikiUser(pending.getEmail(), pending.getName(), "temporary");
        verify(wiki, times(1)).createWikiUser(anyString(), anyString(), anyString());
    }

    @Test
    void skipsWikiOnOuterRollback() throws SQLException {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            admin.approveRegister(pending.getStudentNumber());
            status.setRollbackOnly();
        });

        verify(connection).rollback();
        verifyNoInteractions(wiki);
    }

    @Test
    void wikiFailureDoesNotUndoApproval() throws SQLException {
        when(wiki.createWikiUser(anyString(), anyString(), anyString())).thenThrow(new IllegalStateException());
        admin.approveRegister(pending.getStudentNumber());

        verify(wiki).createWikiUser(pending.getEmail(), pending.getName(), "temporary");
        verify(connection).commit();
        verify(connection, never()).rollback();
    }
}
