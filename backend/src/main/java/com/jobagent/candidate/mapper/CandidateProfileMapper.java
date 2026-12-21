package com.jobagent.candidate.mapper;

import com.jobagent.candidate.dto.CandidateProfileRequest;
import com.jobagent.candidate.dto.CandidateProfileResponse;
import com.jobagent.candidate.entity.CandidateProfile;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface CandidateProfileMapper {

    CandidateProfile toEntity(CandidateProfileRequest request);

    CandidateProfileResponse toResponse(CandidateProfile entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(CandidateProfileRequest request, @MappingTarget CandidateProfile entity);
}
