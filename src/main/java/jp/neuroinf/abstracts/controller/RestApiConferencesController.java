package jp.neuroinf.abstracts.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.core.RestSuccessResponseBody;
import jp.neuroinf.abstracts.dto.AbstractDto;
import jp.neuroinf.abstracts.dto.AbstractSimpleDto;
import jp.neuroinf.abstracts.dto.ConferenceDto;
import jp.neuroinf.abstracts.dto.ConferenceSimpleDto;
import jp.neuroinf.abstracts.form.AbstractEditForm;
import jp.neuroinf.abstracts.form.ConferenceCreateForm;
import jp.neuroinf.abstracts.form.ConferenceUpdateAbstractGroupsForm;
import jp.neuroinf.abstracts.form.ConferenceUpdateForm;
import jp.neuroinf.abstracts.form.ConferenceUpdateGeoForm;
import jp.neuroinf.abstracts.form.ConferenceUpdateInfoForm;
import jp.neuroinf.abstracts.form.ConferenceUpdateOwnersForm;
import jp.neuroinf.abstracts.form.ConferenceUpdateScheduleForm;
import jp.neuroinf.abstracts.service.AbstractService;
import jp.neuroinf.abstracts.service.ConferenceService;

@RestController
@RequestMapping("/api/conferences")
public class RestApiConferencesController {

  private final ConferenceService conferenceService;
  private final AbstractService abstractService;

  public RestApiConferencesController(ConferenceService conferenceService, AbstractService abstractService) {
    this.conferenceService = conferenceService;
    this.abstractService = abstractService;
  }

  @GetMapping("")
  public List<ConferenceSimpleDto> listConference(
      @AuthenticationPrincipal AccountDetails user) {
    return this.conferenceService.getConferenceList(user);
  }

  @PostMapping("")
  public ConferenceSimpleDto createConference(@AuthenticationPrincipal AccountDetails user,
      @Valid ConferenceCreateForm form) {
    return this.conferenceService.createConference(user, form);
  }

  @GetMapping("/{uuid}")
  public ConferenceDto retrieveConference(@AuthenticationPrincipal AccountDetails user, @PathVariable String uuid) {
    return this.conferenceService.getConference(user, uuid);
  }

  @GetMapping("/{uuid}/abstracts")
  public List<AbstractSimpleDto> listConferenceAbstracts(@AuthenticationPrincipal AccountDetails user,
      @PathVariable String uuid) {
    return this.conferenceService.getConferenceAbstracts(user, uuid);
  }

  @PostMapping("/{uuid}/abstracts")
  public AbstractDto createConferenceAbstract(@AuthenticationPrincipal AccountDetails user,
      @PathVariable String uuid, @Valid @RequestBody AbstractEditForm form) {
    return this.abstractService.createAbstract(user, uuid, form);
  }

  @GetMapping("/{uuid}/allAbstracts")
  public List<AbstractDto> listConferenceAllAbstracts(@AuthenticationPrincipal AccountDetails user,
      @PathVariable String uuid) {
    return this.conferenceService.getConferenceAllAbstracts(user, uuid);
  }

  @PutMapping("/{uuid}")
  public ConferenceDto updateConference(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateForm form) {
    return this.conferenceService.updateConference(user, uuid, form);
  }

  @PutMapping("/{uuid}/abstractGroups")
  public ConferenceDto updateConferenceAbstractGroups(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateAbstractGroupsForm form) {
    return this.conferenceService.updateConferenceAbstractGroups(user, uuid, form);
  }

  @PutMapping("/{uuid}/geo")
  public ConferenceDto updateConferenceGeo(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateGeoForm form) {
    return this.conferenceService.updateConferenceGeo(user, uuid, form);
  }

  @PutMapping("/{uuid}/schedule")
  public ConferenceDto updateConferenceSchedule(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateScheduleForm form) {
    return this.conferenceService.updateConferenceSchedule(user, uuid, form);
  }

  @PutMapping("/{uuid}/info")
  public ConferenceDto updateConferenceInfo(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateInfoForm form) {
    return this.conferenceService.updateConferenceInfo(user, uuid, form);
  }

  @PutMapping("/{uuid}/owners")
  public ConferenceDto updateConferenceOwners(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateOwnersForm form) {
    return this.conferenceService.updateConferenceOwners(user, uuid, form);
  }

  @DeleteMapping("/{uuid}")
  public RestSuccessResponseBody deleteConference(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid) {
    this.conferenceService.deleteConference(user, uuid);
    return RestSuccessResponseBody.SUCCESS;
  }

}
