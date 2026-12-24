package jp.neuroinf.abstracts.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Supplier;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.persistence.EntityManager;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.entity.Abstract;
import jp.neuroinf.abstracts.entity.AbstractAbstractGroup;
import jp.neuroinf.abstracts.entity.AbstractGroup;
import jp.neuroinf.abstracts.entity.AbstractOwners;
import jp.neuroinf.abstracts.entity.AbstractState;
import jp.neuroinf.abstracts.entity.Account;
import jp.neuroinf.abstracts.entity.AccountFavorites;
import jp.neuroinf.abstracts.entity.Affiliation;
import jp.neuroinf.abstracts.entity.Author;
import jp.neuroinf.abstracts.entity.AuthorAffiliations;
import jp.neuroinf.abstracts.entity.Conference;
import jp.neuroinf.abstracts.support.IntegrationTest;
import jp.neuroinf.abstracts.support.TestData;

/**
 * The number of SQL statements of a list does not grow with each entry.
 */
@IntegrationTest
class ListQueriesTest {

  private static final int COUNT = 40;
  private static final int MAX_STATEMENTS = 20;

  @Autowired
  private ConferenceService conferenceService;

  @Autowired
  private AbstractService abstractService;

  @Autowired
  private FavoriteService favoriteService;

  @Autowired
  private EntityManager entityManager;

  @Autowired
  private TestData testData;

  private AccountDetails user;
  private String conferenceUuid;

  @BeforeEach
  void createAbstracts() {
    Account account = this.testData.account("manager@example.com");
    Conference conference = this.testData.conference("LIST", account);
    AbstractGroup group = this.testData.abstractGroup(conference, 1, "P");
    for (int i = 0; i < COUNT; i++) {
      Account owner = this.testData.account("owner" + i + "@example.com");
      Abstract abstract_ = this.testData.abstract_(conference, account, AbstractState.ACCEPTED);
      // in reverse, so that the order of the list differs from the order of creation
      abstract_.setSortId((1 << 16) | (COUNT - i));
      abstract_.setTitle("Title " + (COUNT - i));
      addDetails(abstract_, group, owner);
      AccountFavorites favorite = new AccountFavorites();
      favorite.setAccount(account);
      favorite.setAbstract_(abstract_);
      this.entityManager.persist(favorite);
    }
    this.user = new AccountDetails(account);
    this.conferenceUuid = conference.getUuid();
  }

  private void addDetails(Abstract abstract_, AbstractGroup group, Account owner) {
    Affiliation affiliation = new Affiliation();
    affiliation.setSection("Section");
    affiliation.setPosition(0);
    affiliation.setAbstract_(abstract_);
    this.entityManager.persist(affiliation);
    Author author = abstract_.getAuthors().get(0);
    AuthorAffiliations authorAffiliation = new AuthorAffiliations();
    authorAffiliation.setAuthor(author);
    authorAffiliation.setAffiliation(affiliation);
    this.entityManager.persist(authorAffiliation);
    // every second abstract has no group
    if (abstract_.getSortId() % 2 == 0) {
      AbstractAbstractGroup assigned = new AbstractAbstractGroup();
      assigned.setAbstract_(abstract_);
      assigned.setAbstractGroup(group);
      this.entityManager.persist(assigned);
    }
    AbstractOwners abstractOwner = new AbstractOwners();
    abstractOwner.setAbstract_(abstract_);
    abstractOwner.setOwner(owner);
    this.entityManager.persist(abstractOwner);
  }

  private <T> List<T> list(Supplier<List<T>> query) {
    this.entityManager.flush();
    this.entityManager.clear();
    Statistics statistics = this.entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
    boolean enabled = statistics.isStatisticsEnabled();
    statistics.setStatisticsEnabled(true);
    try {
      long before = statistics.getPrepareStatementCount();
      List<T> result = query.get();
      long statements = statistics.getPrepareStatementCount() - before;
      assertTrue(statements <= MAX_STATEMENTS, statements + " statements for " + result.size() + " entries");
      return result;
    } finally {
      statistics.setStatisticsEnabled(enabled);
    }
  }

  @Test
  void acceptedAbstracts() {
    var abstracts = list(() -> this.conferenceService.getConferenceAbstracts(null, this.conferenceUuid));
    assertEquals(COUNT, abstracts.size());
    for (int i = 0; i < COUNT; i++) {
      var dto = abstracts.get(i);
      assertEquals("Title " + (i + 1), dto.getTitle());
      assertEquals((i + 1) % 2 == 0, dto.getAbstractGroupUuid() != null);
      assertEquals(List.of(dto.getAffiliations().get(0).getUuid()), dto.getAuthors().get(0).getAffiliationUuids());
    }
  }

  @Test
  void allAbstracts() {
    var abstracts = list(() -> this.conferenceService.getConferenceAllAbstracts(this.user, this.conferenceUuid));
    assertEquals(COUNT, abstracts.size());
    assertEquals("Title 1", abstracts.get(0).getTitle());
    assertEquals(2, abstracts.get(0).getOwners().size());
  }

  @Test
  void ownAbstracts() {
    assertEquals(COUNT, list(() -> this.abstractService.getOwnAbstracts(this.user)).size());
  }

  @Test
  void favorites() {
    assertEquals(COUNT, list(() -> this.favoriteService.getFavorites(this.user)).size());
  }

  @Test
  void conferences() {
    for (int i = 0; i < COUNT; i++) {
      this.testData.conference("C" + i, null);
    }
    assertTrue(list(() -> this.conferenceService.getConferenceList(this.user)).size() > COUNT);
  }

}
