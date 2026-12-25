package jp.neuroinf.abstracts.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.dto.BannerDto;
import jp.neuroinf.abstracts.service.BannerService;

@RestController
@RequestMapping("/api/banners")
public class RestApiBannersController {

  private final BannerService bannerService;

  public RestApiBannersController(BannerService bannerService) {
    this.bannerService = bannerService;
  }

  @GetMapping("/{uuid}")
  public BannerDto retrieveBanner(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid) {
    return this.bannerService.getBanner(user, uuid);
  }

  @GetMapping("/{uuid}/image")
  public ResponseEntity<byte[]> imageBanner(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid) {
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(this.bannerService.getBannerImage(user, uuid));
  }

}
