package com.mjsec.lms.studygroup.service;

import com.mjsec.lms.studygroup.domain.GroupMember;
import com.mjsec.lms.studygroup.domain.StudyGroup;
import com.mjsec.lms.studygroup.domain.type.GroupMemberRole;
import com.mjsec.lms.studygroup.dto.StudyGroupDetailDto;
import com.mjsec.lms.user.domain.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StudyGroupDetailMapperTest {
    private final StudyGroup group = StudyGroup.builder().studyId(7L).name("Java").build();

    @Test
    void keepsMenteeOrderAndSeparatesMentor() {
        var dto = StudyGroupDetailMapper.toDto(group, List.of(
                member(GroupMemberRole.MENTEE, 3L),
                member(GroupMemberRole.MENTOR, 1L),
                member(GroupMemberRole.MENTEE, 2L)));

        assertThat(dto.getStudyId()).isEqualTo(7L);
        assertThat(dto.getName()).isEqualTo("Java");
        assertThat(dto.getMentorName()).isEqualTo("user1");
        assertThat(dto.getMentorStudentNumber()).isEqualTo(1L);
        assertThat(dto.getMenteeCount()).isEqualTo(2);
        assertThat(dto.getMenteeList()).extracting(StudyGroupDetailDto.MenteeInfo::getStudentNumber)
                .containsExactly(3L, 2L);
        assertThat(dto.getMenteeList().get(0).getEmail()).isEqualTo("3@example.org");
    }

    @Test
    void emptyGroupHasNoMentorOrMentees() {
        var dto = StudyGroupDetailMapper.toDto(group, List.of());

        assertThat(dto.getMentorName()).isNull();
        assertThat(dto.getMentorStudentNumber()).isNull();
        assertThat(dto.getMenteeList()).isEmpty();
        assertThat(dto.getMenteeCount()).isZero();
    }

    private GroupMember member(GroupMemberRole role, Long number) {
        var user = User.builder().studentNumber(number).name("user" + number)
                .email(number + "@example.org").build();
        return GroupMember.builder().role(role).user(user).build();
    }
}
