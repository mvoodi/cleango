package com.cleango.cleaner.service;

import com.cleango.cleaner.domain.CleanerProfile;
import com.cleango.cleaner.dto.CleanerProfileResponse;
import com.cleango.cleaner.dto.CleanerWorkInfo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Entity to DTO mapping of cleaner profiles. */
@Mapper
public interface CleanerMapper {

  @Mapping(target = "mayTakeFeedOrders", expression = "java(profile.mayTakeFeedOrders())")
  CleanerProfileResponse toResponse(CleanerProfile profile);

  @Mapping(target = "mayWork", expression = "java(profile.mayWork())")
  @Mapping(target = "mayTakeFeedOrders", expression = "java(profile.mayTakeFeedOrders())")
  CleanerWorkInfo toWorkInfo(CleanerProfile profile);
}
