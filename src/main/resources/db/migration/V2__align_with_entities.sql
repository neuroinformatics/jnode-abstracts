-- Bring databases created by earlier versions in line with the entities: Hibernate only adds missing tables and columns, and
-- leaves existing constraints as they are.

-- a conference is deleted together with its abstracts, and with the groups they are assigned to
ALTER TABLE abstract DROP CONSTRAINT FK68rgek9jeq595aqljqvmisa79;
ALTER TABLE abstract ADD CONSTRAINT FK68rgek9jeq595aqljqvmisa79 FOREIGN KEY (conference_uuid) REFERENCES conference (uuid) ON DELETE CASCADE;

ALTER TABLE abstract_abstract_group DROP CONSTRAINT FK20vnc7kqgq6lpo97esn2udq52;
ALTER TABLE abstract_abstract_group ADD CONSTRAINT FK20vnc7kqgq6lpo97esn2udq52 FOREIGN KEY (abstract_group_uuid) REFERENCES abstract_group (uuid) ON DELETE CASCADE;

UPDATE conference SET has_presentation_prefs = FALSE WHERE has_presentation_prefs IS NULL;
ALTER TABLE conference MODIFY COLUMN has_presentation_prefs bit NOT NULL;
