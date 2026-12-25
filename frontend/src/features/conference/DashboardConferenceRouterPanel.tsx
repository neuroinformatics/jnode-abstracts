import React from 'react';

import { Route, Routes, useParams } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import ForbiddenAccess from '../../common/ForbiddenAccess';
import LoadingOverlay from '../../common/LoadingOverlay';
import PageNotFound from '../../common/PageNotFound';
import { isApiFailed, isApiPreparing } from '../../entities/api';
import DashboardAbstractsPanel from '../abstract/DashboardAbstractsPanel';
import { selectUserInfo } from '../user/userSlice';
import {
  getConferenceDetail,
  selectConferenceInfo,
  selectConferencesInfo,
  selectGetDetailState,
  selectGetListState,
  unsetConferenceDetail,
} from './conferenceSlice';
import DashboardConferencePanel from './DashboardConferencePanel';

const DashboardConferenceRouterPanel: React.FC = () => {
  const { uuid } = useParams();

  const dispatch = useAppDispatch();
  const userInfo = useAppSelector(selectUserInfo);
  const conferencesInfo = useAppSelector(selectConferencesInfo);
  const conferenceInfo = useAppSelector(selectConferenceInfo);
  const listState = useAppSelector(selectGetListState);
  const detailState = useAppSelector(selectGetDetailState);

  const conferenceUuid = uuid != null ? (conferencesInfo.allIds.includes(uuid) ? uuid : null) : null;
  const isAdmin = userInfo?.isAdmin ?? false;

  React.useEffect(() => {
    if (conferenceUuid != null) {
      dispatch(getConferenceDetail(conferenceUuid));
    }
    return () => {
      dispatch(unsetConferenceDetail());
    };
  }, [conferenceUuid, dispatch]);

  // keep the page, and the input in it, while the list is only refreshed
  const isListLoaded = conferencesInfo.allIds.length > 0;
  if ((!isListLoaded && isApiPreparing(listState)) || (conferenceUuid != null && isApiPreparing(detailState))) {
    return <LoadingOverlay message="Loading..." />;
  }
  if ((!isListLoaded && isApiFailed(listState)) || isApiFailed(detailState) || conferenceInfo == null) {
    return <PageNotFound />;
  }
  if (!isAdmin && !conferenceInfo.isOwner) {
    return <ForbiddenAccess />;
  }

  return (
    <Routes>
      <Route path="/" element={<DashboardConferencePanel conference={conferenceInfo} />} />
      <Route path="/abstracts" element={<DashboardAbstractsPanel conference={conferenceInfo} />} />
      <Route path="*" element={<PageNotFound />} />
    </Routes>
  );
};

export default DashboardConferenceRouterPanel;
