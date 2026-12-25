package jp.neuroinf.abstracts.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.dto.AbstractDto;
import jp.neuroinf.abstracts.dto.FigureDto;
import jp.neuroinf.abstracts.form.FigureUpdateForm;
import jp.neuroinf.abstracts.service.FigureService;

@RestController
@RequestMapping("/api/figures")
public class RestApiFiguresController {

  private final FigureService figureService;

  public RestApiFiguresController(FigureService abstractService) {
    this.figureService = abstractService;
  }

  @GetMapping("/{uuid}")
  public FigureDto retrieveFigure(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid) {
    return this.figureService.getFigure(user, uuid);
  }

  @GetMapping("/{uuid}/image")
  public ResponseEntity<byte[]> imageFigure(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid) {
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(this.figureService.getFigureImage(user, uuid));
  }

  @PutMapping("/{uuid}")
  public AbstractDto updateFigure(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid,
      @Valid FigureUpdateForm form) {
    return this.figureService.updateFigure(user, uuid, form);
  }

  @DeleteMapping("/{uuid}")
  public AbstractDto deleteFigure(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid) {
    return this.figureService.deleteFigure(user, uuid);
  }

}
