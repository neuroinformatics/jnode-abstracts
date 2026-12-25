package jp.neuroinf.abstracts.service;

import java.io.IOException;

import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import jp.neuroinf.abstracts.component.FileStorage;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.core.AppException;
import jp.neuroinf.abstracts.core.AppException.Reason;
import jp.neuroinf.abstracts.core.AppProperties;
import jp.neuroinf.abstracts.dto.AbstractDto;
import jp.neuroinf.abstracts.dto.FigureDto;
import jp.neuroinf.abstracts.entity.Abstract;
import jp.neuroinf.abstracts.entity.Account;
import jp.neuroinf.abstracts.entity.Figure;
import jp.neuroinf.abstracts.form.FigureUpdateForm;
import jp.neuroinf.abstracts.form.FigureUploadForm;
import jp.neuroinf.abstracts.repository.FigureRepository;
import jp.neuroinf.abstracts.utility.ImageUtility;

@Service
public class FigureService {

  private static final String RESPONSE_MESSAGE_NO_FIGURE_DATA = "no figure data found";

  private final FigureRepository figureRepository;
  private final AbstractService abstractService;
  private final PermissionService permissionService;
  private final FileStorage fileStorage;
  private final AppProperties appProperties;

  public FigureService(FigureRepository figureRepository, AbstractService abstractService,
      PermissionService permissionService, FileStorage fileStorage, AppProperties appProperties) {
    this.figureRepository = figureRepository;
    this.abstractService = abstractService;
    this.permissionService = permissionService;
    this.fileStorage = fileStorage;
    this.appProperties = appProperties;
  }

  @Transactional
  public FigureDto getFigure(AccountDetails user, String uuid) throws AppException {
    return FigureDto.of(requireReadableFigure(user, uuid));
  }

  @Transactional
  public byte[] getFigureImage(AccountDetails user, String uuid) throws AppException {
    requireReadableFigure(user, uuid);
    try {
      return this.fileStorage.read(this.appProperties.getPathFigures(), uuid);
    } catch (IOException e) {
      throw new AppException(Reason.NOT_FOUND, RESPONSE_MESSAGE_NO_FIGURE_DATA, e);
    }
  }

  private Figure requireReadableFigure(AccountDetails user, String uuid) throws AppException {
    final Account account = this.permissionService.findAccount(user);
    final Figure figure = this.figureRepository.findFirstByUuid(uuid);
    if (figure == null || !this.permissionService.isAbstractReadable(figure.getAbstract_(), account)) {
      throw new AppException(Reason.NOT_FOUND, RESPONSE_MESSAGE_NO_FIGURE_DATA);
    }
    return figure;
  }

  /**
   * Adds a figure after the existing ones, up to the number of figures the conference allows.
   */
  @Transactional
  public AbstractDto uploadFigure(AccountDetails user, String abstractUuid, FigureUploadForm form)
      throws AppException {
    final Account account = this.permissionService.requireAccount(user);
    final Abstract abstract_ = this.abstractService.requireAbstract(abstractUuid);
    this.abstractService.requireContentEditor(abstract_, account);
    if (abstract_.getFigures().size() >= abstract_.getConference().getAbstractMaxFigures()) {
      throw new AppException(Reason.INVALID,
          String.format("Up to %d figures are allowed", abstract_.getConference().getAbstractMaxFigures()));
    }
    ImageUtility.requireImage(form.getFile());
    final Figure figure = new Figure();
    figure.setCaption(form.getCaption().strip());
    figure.setPosition(abstract_.getFigures().stream().mapToInt(Figure::getPosition).max().orElse(-1) + 1);
    figure.setAbstract_(abstract_);
    abstract_.getFigures().add(figure);
    this.figureRepository.saveAndFlush(figure);
    // write the file last, failing the request (and rolling back the figure row) if it cannot be written
    this.fileStorage.write(this.appProperties.getPathFigures(), figure.getUuid(), form.getFile());
    return AbstractDto.of(abstract_);
  }

  @Transactional
  public AbstractDto updateFigure(AccountDetails user, String uuid, FigureUpdateForm form)
      throws AppException {
    final Account account = this.permissionService.requireAccount(user);
    final Figure figure = requireFigure(uuid);
    final Abstract abstract_ = figure.getAbstract_();
    this.abstractService.requireContentEditor(abstract_, account);
    figure.setCaption(form.getCaption().strip());
    this.figureRepository.flush();
    return AbstractDto.of(abstract_);
  }

  @Transactional
  public AbstractDto deleteFigure(AccountDetails user, String uuid) throws AppException {
    final Account account = this.permissionService.requireAccount(user);
    final Figure figure = requireFigure(uuid);
    final Abstract abstract_ = figure.getAbstract_();
    this.abstractService.requireContentEditor(abstract_, account);
    abstract_.getFigures().remove(figure);
    this.figureRepository.flush();
    this.fileStorage.delete(this.appProperties.getPathFigures(), uuid);
    return AbstractDto.of(abstract_);
  }

  private Figure requireFigure(String uuid) throws AppException {
    final Figure figure = this.figureRepository.findFirstByUuid(uuid);
    if (figure == null) {
      throw new AppException(Reason.NOT_FOUND, RESPONSE_MESSAGE_NO_FIGURE_DATA);
    }
    return figure;
  }

}
