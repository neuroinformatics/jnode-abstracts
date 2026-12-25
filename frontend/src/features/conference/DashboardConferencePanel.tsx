import classNames from 'classnames';
import React from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import GeneralPanel from '../../common/GeneralPanel';
import HeaderTitle from '../../common/HeaderTitle';
import UnsavedChangesGuard from '../../common/UnsavedChangesGuard';
import { ApiAsyncStatus } from '../../entities/api';
import type { ConferenceEntity } from '../../entities/conference';
import { selectUserInfo } from '../user/userSlice';
import ConferenceNotice from './ConferenceNotice';
import { getConferenceDetail, selectIsConflict, selectPageActionState } from './conferenceSlice';
import type { TAB } from './DashboardConferenceTab';
import DashboardConferenceTabDelete from './DashboardConferenceTabDelete';
import DashboardConferenceTabGeneral from './DashboardConferenceTabGeneral';
import DashboardConferenceTabGroups from './DashboardConferenceTabGroups';
import DashboardConferenceTabInfo from './DashboardConferenceTabInfo';
import DashboardConferenceTabMaps from './DashboardConferenceTabMaps';
import DashboardConferenceTabOwner from './DashboardConferenceTabOwner';
import DashboardConferenceTabSchedule from './DashboardConferenceTabSchedule';

interface Props {
  conference: ConferenceEntity;
}

const DashboardConferencePanel: React.FC<Props> = (props) => {
  const { conference } = props;
  const location = useLocation();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const userInfo = useAppSelector(selectUserInfo);
  const isConflict = useAppSelector(selectIsConflict);
  const pageActionState = useAppSelector(selectPageActionState);
  const isAdmin = userInfo?.isAdmin ?? false;

  const [changedTabs, setChangedTabs] = React.useState<TAB[]>([]);
  const isChangedRef = React.useRef<boolean>(false);
  // counts how often a tab was saved, to start it again with the saved settings
  const [revisions, setRevisions] = React.useState<Partial<Record<TAB, number>>>({});

  const onChanged = React.useCallback((key: TAB, isChanged: boolean) => {
    setChangedTabs((prev) => {
      if (prev.includes(key) === isChanged) {
        return prev;
      }
      return isChanged ? [...prev, key] : prev.filter((k) => k !== key);
    });
  }, []);
  const onSaved = React.useCallback((key: TAB) => {
    setRevisions((prev) => ({ ...prev, [key]: (prev[key] ?? 0) + 1 }));
  }, []);
  const onDeleted = () => {
    isChangedRef.current = false;
  };
  React.useEffect(() => {
    isChangedRef.current = changedTabs.length > 0;
  }, [changedTabs]);

  const tabProps = { conference, onChanged, onSaved };

  const tabs: { key: TAB; label: string; element: React.ReactNode }[] = [
    { key: 'general', label: 'General', element: <DashboardConferenceTabGeneral {...tabProps} /> },
    { key: 'groups', label: 'Groups', element: <DashboardConferenceTabGroups {...tabProps} /> },
    { key: 'maps', label: 'Maps', element: <DashboardConferenceTabMaps {...tabProps} /> },
    { key: 'schedule', label: 'Schedule', element: <DashboardConferenceTabSchedule {...tabProps} /> },
    { key: 'info', label: 'Info text', element: <DashboardConferenceTabInfo {...tabProps} /> },
    { key: 'owner', label: 'Owner', element: <DashboardConferenceTabOwner {...tabProps} /> },
    ...(isAdmin
      ? [
          {
            key: 'delete' as const,
            label: 'Delete',
            element: <DashboardConferenceTabDelete conference={conference} onDeleted={onDeleted} />,
          },
        ]
      : []),
  ];
  const tab = tabs.find((t) => `#${t.key}` === location.hash)?.key ?? 'general';

  return (
    <div className="conference">
      <HeaderTitle title={conference.name} />
      <ConferenceNotice conference={conference} />
      <GeneralPanel title="Admin Panel">
        {isConflict && (
          <div className="alert alert-danger" role="alert">
            <p>
              Someone else changed the settings of this conference after you opened them, so your changes were not
              saved. Copy what you want to keep, then load the current settings and add it there.
            </p>
            <button
              type="button"
              className="btn btn-sm btn-danger"
              onClick={() => dispatch(getConferenceDetail(conference.uuid))}
            >
              Discard my changes and load the current settings
            </button>
          </div>
        )}
        <ul className="nav nav-tabs mb-4">
          {tabs.map((t) => (
            <li key={t.key} className="nav-item">
              <button
                type="button"
                className={classNames('nav-link', { active: tab === t.key })}
                onClick={() => navigate(`#${t.key}`)}
              >
                {t.label}
              </button>
            </li>
          ))}
        </ul>
        {/* all settings share one version, so nothing else can be saved or changed meanwhile */}
        <fieldset className="tab-content my-2" disabled={pageActionState.status === ApiAsyncStatus.loading}>
          {tabs.map((t) => (
            <div
              key={`${t.key}-${revisions[t.key] ?? 0}`}
              className={classNames('tab-pane', 'fade', { show: tab === t.key, active: tab === t.key })}
            >
              {t.element}
            </div>
          ))}
        </fieldset>
      </GeneralPanel>
      <UnsavedChangesGuard
        isChanged={changedTabs.length > 0}
        isChangedRef={isChangedRef}
        message={`There are unsaved changes in: ${tabs
          .filter((t) => changedTabs.includes(t.key))
          .map((t) => t.label)
          .join(', ')}. Leave the page and discard them?`}
      />
    </div>
  );
};

export default DashboardConferencePanel;
