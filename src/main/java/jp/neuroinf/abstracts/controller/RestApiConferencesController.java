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
  public RestSuccessResponseBody updateConference(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateForm form) {
    this.conferenceService.updateConference(user, uuid, form);
    return RestSuccessResponseBody.SUCCESS;
  }

  @PutMapping("/{uuid}/abstractGroups")
  public RestSuccessResponseBody updateConferenceAbstractGroups(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateAbstractGroupsForm form) {
    this.conferenceService.updateConferenceAbstractGroups(user, uuid, form);
    return RestSuccessResponseBody.SUCCESS;
  }

  @PutMapping("/{uuid}/geo")
  public RestSuccessResponseBody updateConferenceGeo(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateGeoForm form) {
    this.conferenceService.updateConferenceGeo(user, uuid, form);
    return RestSuccessResponseBody.SUCCESS;
  }

  @PutMapping("/{uuid}/schedule")
  public RestSuccessResponseBody updateConferenceSchedule(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateScheduleForm form) {
    this.conferenceService.updateConferenceSchedule(user, uuid, form);
    return RestSuccessResponseBody.SUCCESS;
  }

  @PutMapping("/{uuid}/info")
  public RestSuccessResponseBody updateConferenceInfo(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateInfoForm form) {
    this.conferenceService.updateConferenceInfo(user, uuid, form);
    return RestSuccessResponseBody.SUCCESS;
  }

  @PutMapping("/{uuid}/owners")
  public RestSuccessResponseBody updateConferenceOwners(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid ConferenceUpdateOwnersForm form) {
    this.conferenceService.updateConferenceOwners(user, uuid, form);
    return RestSuccessResponseBody.SUCCESS;
  }

  @DeleteMapping("/{uuid}")
  public RestSuccessResponseBody deleteConference(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid) {
    this.conferenceService.deleteConference(user, uuid);
    return RestSuccessResponseBody.SUCCESS;
  }

}
