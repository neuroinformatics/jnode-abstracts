import classNames from 'classnames';
import type React from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import GeneralPanel from '../../common/GeneralPanel';
import HeaderTitle from '../../common/HeaderTitle';
import type { ConferenceEntity } from '../../entities/conference';
import { selectUserInfo } from '../user/userSlice';
import ConferenceNotice from './ConferenceNotice';
import { getConferenceDetail, selectIsConflict } from './conferenceSlice';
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
  const isAdmin = userInfo?.isAdmin ?? false;

  const tabs: { key: TAB; label: string; element: React.ReactNode }[] = [
    { key: 'general', label: 'General', element: <DashboardConferenceTabGeneral conference={conference} /> },
    { key: 'groups', label: 'Groups', element: <DashboardConferenceTabGroups conference={conference} /> },
    { key: 'maps', label: 'Maps', element: <DashboardConferenceTabMaps conference={conference} /> },
    { key: 'schedule', label: 'Schedule', element: <DashboardConferenceTabSchedule conference={conference} /> },
    { key: 'info', label: 'Info text', element: <DashboardConferenceTabInfo conference={conference} /> },
    { key: 'owner', label: 'Owner', element: <DashboardConferenceTabOwner conference={conference} /> },
    ...(isAdmin
      ? [{ key: 'delete' as const, label: 'Delete', element: <DashboardConferenceTabDelete conference={conference} /> }]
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
        <div className="tab-content my-2">
          {tabs.map((t) => (
            <div key={t.key} className={classNames('tab-pane', 'fade', { show: tab === t.key, active: tab === t.key })}>
              {t.element}
            </div>
          ))}
        </div>
      </GeneralPanel>
    </div>
  );
};

export default DashboardConferencePanel;
