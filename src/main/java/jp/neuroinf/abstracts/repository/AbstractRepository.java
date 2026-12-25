package jp.neuroinf.abstracts.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jp.neuroinf.abstracts.entity.Abstract;

import jakarta.persistence.LockModeType;

@Repository
public interface AbstractRepository extends JpaRepository<Abstract, String> {

  Abstract findFirstByUuid(String uuid);

  // for changes that depend on the current data; has to be the first statement of a transaction, as otherwise MariaDB
  // shows the rest of the data as it was before the wait for the lock
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT a FROM Abstract a WHERE a.uuid = :uuid")
  Abstract findForUpdate(@Param("uuid") String uuid);

  // the group is fetched here, as the side without the foreign key would otherwise need a statement for each abstract
  @Query("SELECT a FROM Abstract a JOIN a.abstractOwners o JOIN a.conference c LEFT JOIN FETCH a.abstractAbstractGroup"
      + " WHERE o.owner.uuid = :accountUuid ORDER BY c.startDate DESC, a.ctime DESC")
  List<Abstract> findByOwner(@Param("accountUuid") String accountUuid);

  @Query("SELECT COUNT(a) > 0 FROM Abstract a JOIN a.abstractOwners o WHERE a.conference.uuid = :conferenceUuid"
      + " AND o.owner.uuid = :accountUuid")
  boolean existsByConferenceAndOwner(@Param("conferenceUuid") String conferenceUuid,
      @Param("accountUuid") String accountUuid);

}
