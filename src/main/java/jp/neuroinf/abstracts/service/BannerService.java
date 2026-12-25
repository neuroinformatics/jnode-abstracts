package jp.neuroinf.abstracts.service;

import java.io.IOException;

import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import jp.neuroinf.abstracts.component.FileStorage;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.core.AppException;
import jp.neuroinf.abstracts.core.AppException.Reason;
import jp.neuroinf.abstracts.core.AppProperties;
import jp.neuroinf.abstracts.dto.BannerDto;
import jp.neuroinf.abstracts.entity.Account;
import jp.neuroinf.abstracts.entity.Banner;
import jp.neuroinf.abstracts.repository.BannerRepository;

@Service
public class BannerService {

  private static final String RESPONSE_MESSAGE_NO_BANNER_DATA = "no banner data found";

  private final BannerRepository bannerRepository;
  private final PermissionService permissionService;
  private final FileStorage fileStorage;
  private final AppProperties appProperties;

  public BannerService(BannerRepository bannerRepository, PermissionService permissionService,
      FileStorage fileStorage, AppProperties appProperties) {
    this.bannerRepository = bannerRepository;
    this.permissionService = permissionService;
    this.fileStorage = fileStorage;
    this.appProperties = appProperties;
  }

  /**
   * Banners are shown to those who can read their conference.
   */
  @Transactional
  public BannerDto getBanner(AccountDetails user, String uuid) throws AppException {
    return BannerDto.of(requireReadableBanner(user, uuid));
  }

  @Transactional
  public byte[] getBannerImage(AccountDetails user, String uuid) throws AppException {
    requireReadableBanner(user, uuid);
    try {
      return this.fileStorage.read(this.appProperties.getPathBanners(), uuid);
    } catch (IOException e) {
      throw new AppException(Reason.NOT_FOUND, RESPONSE_MESSAGE_NO_BANNER_DATA, e);
    }
  }

  private Banner requireReadableBanner(AccountDetails user, String uuid) throws AppException {
    final Account account = this.permissionService.findAccount(user);
    final Banner banner = this.bannerRepository.findFirstByUuid(uuid);
    if (banner == null || !this.permissionService.isConferenceReadable(banner.getConference(), account)) {
      throw new AppException(Reason.NOT_FOUND, RESPONSE_MESSAGE_NO_BANNER_DATA);
    }
    return banner;
  }
}
