package com.jobagent.candidate.mapper;

import com.jobagent.candidate.dto.CandidatePreferenceRequest;
import com.jobagent.candidate.dto.CandidatePreferenceResponse;
import com.jobagent.candidate.entity.CandidatePreference;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface CandidatePreferenceMapper {

    @Mapping(target = "candidateId", source = "candidate.id")
    CandidatePreferenceResponse toResponse(CandidatePreference entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "candidate", ignore = true)
    CandidatePreference toEntity(CandidatePreferenceRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "candidate", ignore = true)
    void updateEntity(CandidatePreferenceRequest request, @MappingTarget CandidatePreference entity);
}
