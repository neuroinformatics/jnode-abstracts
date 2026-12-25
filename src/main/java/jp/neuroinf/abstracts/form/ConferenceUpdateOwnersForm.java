package jp.neuroinf.abstracts.form;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import lombok.Value;

@Value
public class ConferenceUpdateOwnersForm {

  // version of the conference the changes are based on
  private Integer version;

  @NotNull
  private List<String> owners;

}
