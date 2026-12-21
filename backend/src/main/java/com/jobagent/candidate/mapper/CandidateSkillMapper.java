package com.jobagent.candidate.mapper;

import com.jobagent.candidate.dto.CandidateSkillRequest;
import com.jobagent.candidate.dto.CandidateSkillResponse;
import com.jobagent.candidate.entity.CandidateSkill;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface CandidateSkillMapper {

    @Mapping(target = "candidateId", source = "candidate.id")
    CandidateSkillResponse toResponse(CandidateSkill entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "candidate", ignore = true)
    CandidateSkill toEntity(CandidateSkillRequest request);
}
