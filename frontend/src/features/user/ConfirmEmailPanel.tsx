import React from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import AlertPanel from '../../common/AlertPanel';
import GeneralPanel from '../../common/GeneralPanel';
import LoadingOverlay from '../../common/LoadingOverlay';
import { ApiAsyncStatus } from '../../entities/api';
import { showMessage } from '../common/commonSlice';
import { confirmEmail, restore, selectPageActionState, selectUserInfo, unsetPageActionState } from './userSlice';

const ConfirmEmailPanel: React.FC = () => {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const userInfo = useAppSelector(selectUserInfo);
  const pageActionState = useAppSelector(selectPageActionState);

  const [searchParams] = useSearchParams();
  const token = searchParams.get('token') ?? '';

  React.useEffect(() => {
    return () => {
      dispatch(unsetPageActionState());
    };
  }, [dispatch]);

  React.useEffect(() => {
    if (pageActionState.status === ApiAsyncStatus.failed) {
      dispatch(showMessage({ variant: 'danger', message: pageActionState.error ?? '' }));
    }
  }, [dispatch, pageActionState]);

  // confirmed by a button, as mail programs may open links by themselves
  const onSubmitConfirm: React.FormEventHandler<HTMLFormElement> = (e) => {
    e.preventDefault();
    dispatch(confirmEmail({ token })).then((action) => {
      if (confirmEmail.fulfilled.match(action)) {
        dispatch(showMessage({ variant: 'success', message: 'E-Mail address successfully changed.' }));
        if (userInfo != null) {
          // show the new address
          dispatch(restore());
          navigate('/');
        } else {
          navigate('/login');
        }
      }
    });
  };

  return (
    <GeneralPanel title="Confirm E-Mail" size={7}>
      {pageActionState.status === ApiAsyncStatus.loading && <LoadingOverlay message="Changing E-Mail Address..." />}
      {token === '' ? (
        <AlertPanel title="Error" variant="danger">
          No <b>token</b> parameter found.
        </AlertPanel>
      ) : (
        <form onSubmit={onSubmitConfirm}>
          <p className="mb-4">Please confirm that this is the new e-mail address of your account.</p>
          <div className="d-grid">
            <button className="btn btn-primary btn-lg" type="submit">
              Confirm E-Mail Address
            </button>
          </div>
        </form>
      )}
    </GeneralPanel>
  );
};

export default ConfirmEmailPanel;
