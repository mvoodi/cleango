package com.cleango.cleaner.service;

import com.cleango.cleaner.domain.CleanerProfile;
import com.cleango.cleaner.domain.CleanerProfileRepository;
import com.cleango.cleaner.dto.PublicCleanerResponse;
import com.cleango.common.error.ApiException;
import com.cleango.user.dto.UserSummary;
import com.cleango.user.service.UserService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public list of independent cleaners a client can choose from. */
@Service
public class CleanerDirectoryService {

  private final CleanerProfileRepository profiles;
  private final UserService userService;

  public CleanerDirectoryService(CleanerProfileRepository profiles, UserService userService) {
    this.profiles = profiles;
    this.userService = userService;
  }

  /** Lists verified independent cleaners, best rated first. */
  @Transactional(readOnly = true)
  public List<PublicCleanerResponse> list(String district, Long serviceTypeId) {
    String districtFilter = district == null || district.isBlank() ? null : district;
    List<CleanerProfile> found = profiles.findPublic(districtFilter, serviceTypeId);
    Map<Long, UserSummary> names = userService.getSummaries(
        found.stream().map(CleanerProfile::getUserId).toList());
    return found.stream()
        .map(profile -> toResponse(profile, names.get(profile.getUserId())))
        .toList();
  }

  /** Returns one verified independent cleaner. */
  @Transactional(readOnly = true)
  public PublicCleanerResponse get(long cleanerId) {
    CleanerProfile profile = profiles.findById(cleanerId)
        .filter(CleanerProfile::mayTakeFeedOrders)
        .orElseThrow(() -> ApiException.notFound("cleaner.notFound"));
    return toResponse(profile, userService.getSummary(cleanerId));
  }

  private PublicCleanerResponse toResponse(CleanerProfile profile, UserSummary user) {
    return new PublicCleanerResponse(profile.getUserId(), user.fullName(),
        profile.getPhotoFileId(), profile.getDistrict(), profile.getExperienceYears(),
        profile.getAbout(), Set.copyOf(profile.getServiceTypeIds()), profile.getRating(),
        profile.getRatingCount(), profile.getCompletedOrders(), profile.isOnline());
  }
}
