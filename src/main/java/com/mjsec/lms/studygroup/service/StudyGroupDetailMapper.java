package com.mjsec.lms.studygroup.service;

import com.mjsec.lms.studygroup.domain.GroupMember;
import com.mjsec.lms.studygroup.domain.StudyGroup;
import com.mjsec.lms.studygroup.domain.type.GroupMemberRole;
import com.mjsec.lms.studygroup.dto.StudyGroupDetailDto;

import java.util.List;
import java.util.stream.Collectors;

final class StudyGroupDetailMapper {
    private StudyGroupDetailMapper() {}

    static StudyGroupDetailDto toDto(StudyGroup studyGroup, List<GroupMember> members) {
        GroupMember mentor = members.stream()
                .filter(member -> member.getRole() == GroupMemberRole.MENTOR)
                .findFirst()
                .orElse(null);

        List<StudyGroupDetailDto.MenteeInfo> menteeList = members.stream()
                .filter(member -> member.getRole() == GroupMemberRole.MENTEE)
                .map(StudyGroupDetailMapper::createMenteeInfo)
                .collect(Collectors.toList());

        StudyGroupDetailDto.StudyGroupDetailDtoBuilder builder = StudyGroupDetailDto.builder()
                .studyId(studyGroup.getStudyId())
                .name(studyGroup.getName())
                .content(studyGroup.getContent())
                .category(studyGroup.getCategory())
                .generation(studyGroup.getGeneration())
                .studyImage(studyGroup.getStudyImage())
                .status(studyGroup.getStatus())
                .menteeList(menteeList)
                .menteeCount(menteeList.size())
                .createdAt(studyGroup.getCreatedAt())
                .updatedAt(studyGroup.getUpdatedAt());

        // 멘토 정보 설정
        if (mentor != null && mentor.getUser() != null) {
            builder.mentorName(mentor.getUser().getName())
                    .mentorStudentNumber(mentor.getUser().getStudentNumber());
        }

        return builder.build();
    }

    //멘티 정보 DTO 생성
    private static StudyGroupDetailDto.MenteeInfo createMenteeInfo(GroupMember mentee) {

        return StudyGroupDetailDto.MenteeInfo.builder()
                .name(mentee.getUser().getName())
                .studentNumber(mentee.getUser().getStudentNumber())
                .email(mentee.getUser().getEmail())
                .build();
    }
}