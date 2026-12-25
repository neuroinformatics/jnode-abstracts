package jp.neuroinf.abstracts.form;

import jakarta.validation.constraints.NotNull;
import lombok.Value;

@Value
public class ConferenceUpdateInfoForm {

  // version of the conference the changes are based on
  private Integer version;

  @NotNull
  private String info;

}
