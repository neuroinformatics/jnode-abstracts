import type { ConferenceEntity } from '../../entities/conference';

export const TABS = ['general', 'groups', 'maps', 'schedule', 'info', 'owner', 'delete'] as const;
export type TAB = (typeof TABS)[number];

export interface DashboardConferenceTabProps {
  conference: ConferenceEntity;
}

export interface DashboardConferenceSettingsTabProps extends DashboardConferenceTabProps {
  // tells whether the tab has unsaved changes
  onChanged: (tab: TAB, isChanged: boolean) => void;
  // starts the tab again with the saved settings, leaving the input of the other tabs
  onSaved: (tab: TAB) => void;
}
