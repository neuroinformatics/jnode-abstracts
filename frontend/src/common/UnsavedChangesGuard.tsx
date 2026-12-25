import React from 'react';
import { Button, Modal } from 'react-bootstrap';
import { useBlocker } from 'react-router-dom';

interface Props {
  isChanged: boolean;
  // read when leaving the page, which may happen before a state update is rendered
  isChangedRef: React.RefObject<boolean>;
  message: string;
}

/**
 * Asks before leaving the page with unsaved changes.
 */
const UnsavedChangesGuard: React.FC<Props> = (props) => {
  const { isChanged, isChangedRef, message } = props;

  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) => isChangedRef.current && currentLocation.pathname !== nextLocation.pathname,
  );
  React.useEffect(() => {
    if (!isChanged) {
      return;
    }
    const onBeforeUnload = (e: BeforeUnloadEvent) => {
      e.preventDefault();
    };
    window.addEventListener('beforeunload', onBeforeUnload);
    return () => window.removeEventListener('beforeunload', onBeforeUnload);
  }, [isChanged]);

  return (
    <Modal show={blocker.state === 'blocked'} onHide={() => blocker.reset?.()}>
      <Modal.Header closeButton>
        <Modal.Title>Unsaved changes</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        <p>{message}</p>
      </Modal.Body>
      <Modal.Footer>
        <Button variant="secondary" onClick={() => blocker.reset?.()}>
          Stay
        </Button>
        <Button variant="danger" onClick={() => blocker.proceed?.()}>
          Leave
        </Button>
      </Modal.Footer>
    </Modal>
  );
};

export default UnsavedChangesGuard;
