import classNames from 'classnames';
import React from 'react';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import validateSchema from '../../assets/schema/ScheduleJSON.json?validator';
import { ApiAsyncStatus } from '../../entities/api';
import { showMessage } from '../common/commonSlice';
import { selectPageActionState, unsetPageActionState, updateConferenceSchedule } from './conferenceSlice';
import type { DashboardConferenceSettingsTabProps } from './DashboardConferenceTab';

const validateJson = (text: string): boolean => {
  try {
    return validateSchema(JSON.parse(text));
  } catch {
    return false;
  }
};

const DashboardConferenceTabSchedule: React.FC<DashboardConferenceSettingsTabProps> = (props) => {
  const { conference, onChanged, onSaved } = props;

  const dispatch = useAppDispatch();
  const [schedule, setSchedule] = React.useState<string>(conference.schedule ?? '');
  const [wasValidated, setWasValidated] = React.useState<boolean>(false);
  const [isValidJson, setIsValidJson] = React.useState<boolean>(false);
  const [isChanged, setIsChanged] = React.useState<boolean>(false);
  const pageActionState = useAppSelector(selectPageActionState);

  React.useEffect(() => {
    if (pageActionState.type === 'schedule') {
      if (pageActionState.status === ApiAsyncStatus.idle) {
        const message = 'Schedule successfully updated.';
        dispatch(showMessage({ variant: 'success', message }));
        dispatch(unsetPageActionState());
        onSaved('schedule');
      } else if (pageActionState.status === ApiAsyncStatus.failed) {
        dispatch(showMessage({ variant: 'danger', message: pageActionState.error ?? '' }));
        dispatch(unsetPageActionState());
      }
    }
  }, [dispatch, onSaved, pageActionState.error, pageActionState.status, pageActionState.type]);

  React.useEffect(() => {
    onChanged('schedule', isChanged);
  }, [isChanged, onChanged]);

  const onChangeSchedule: React.ChangeEventHandler<HTMLTextAreaElement> = (e) => {
    setSchedule(e.target.value);
    setWasValidated(false);
    setIsChanged(true);
  };

  const onSubmitJson = React.useCallback<React.FormEventHandler<HTMLFormElement>>(
    (e) => {
      e.preventDefault();
      const json = schedule.trim();
      setSchedule(json);
      setWasValidated(true);
      const isValid = json === '' || validateJson(json);
      setIsValidJson(isValid);
      if (isValid) {
        dispatch(
          updateConferenceSchedule({ uuid: conference.uuid, schedule: schedule.trim(), version: conference.version }),
        );
      }
    },
    [conference.uuid, conference.version, dispatch, schedule],
  );

  return (
    <div className="row">
      <form onSubmit={onSubmitJson}>
        <div>
          <textarea
            className={classNames('form-control', wasValidated && !isValidJson && 'is-invalid')}
            placeholder="Conference schedule information. Requires well-formed JSON."
            rows={12}
            maxLength={10000}
            onChange={onChangeSchedule}
            value={schedule}
          />
          <div className="invalid-feedback">Data is not formatted according to well-formed JSON.</div>
        </div>
        <div>
          <button type="submit" className="btn btn-success my-3" disabled={!isChanged}>
            Save
          </button>
        </div>
      </form>
    </div>
  );
};

export default DashboardConferenceTabSchedule;
