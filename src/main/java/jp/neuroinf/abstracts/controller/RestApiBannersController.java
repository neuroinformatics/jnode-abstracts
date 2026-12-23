package jp.neuroinf.abstracts.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletResponse;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.dto.BannerDto;
import jp.neuroinf.abstracts.entity.Account;
import jp.neuroinf.abstracts.service.BannerService;
import jp.neuroinf.abstracts.service.PermissionService;

@RestController
@RequestMapping("/api/banners")
public class RestApiBannersController {

  private final PermissionService permissionService;
  private final BannerService bannerService;

  public RestApiBannersController(PermissionService permissionService, BannerService bannerService) {
    this.permissionService = permissionService;
    this.bannerService = bannerService;
  }

  @GetMapping("/{uuid}")
  public BannerDto retrieveBanner(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid)
      throws ResponseStatusException {
    BannerDto banner = this.bannerService.getBanner(this.permissionService.findAccount(user), uuid);
    if (banner == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "no banner data found");
    }
    return banner;
  }

  @GetMapping("/{uuid}/image")
  public void imageBanner(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid,
      HttpServletResponse response) throws ResponseStatusException {
    Account account = this.permissionService.findAccount(user);
    try {
      this.bannerService.downloadBannerImage(account, uuid, response);
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "no banner data found");
    }
  }

}
