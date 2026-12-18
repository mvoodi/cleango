package com.cleango.company;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cleango.common.security.Role;
import com.cleango.testing.IntegrationTest;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CompanyIT extends IntegrationTest {

  @Test
  void companyIsApprovedHiresCleanersAndAssignsOrders() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser owner = newUser(Role.CLIENT);
    TestUser staff = newUser(Role.CLIENT);
    TestUser client = newUser(Role.CLIENT);

    long companyId = read(postAs(owner, "/api/company/application", companyForm(owner))
        .andExpect(jsonPath("$.verificationStatus").value("PENDING"))).get("id").asLong();
    getAs(owner, "/api/company/staff").andExpect(status().isForbidden());

    postAs(admin, "/api/admin/applications/companies/{id}/approve", null, companyId)
        .andExpect(jsonPath("$.verificationStatus").value("APPROVED"));
    getAs(owner, "/api/company").andExpect(jsonPath("$.name").value("Чистый дом"));

    long invitationId = read(postAs(owner, "/api/company/invitations",
        Map.of("login", staff.phone())).andExpect(status().isCreated())).get("id").asLong();
    postAs(owner, "/api/company/invitations", Map.of("login", staff.phone()))
        .andExpect(status().isConflict());
    getAs(staff, "/api/invitations").andExpect(jsonPath("$.length()").value(1));
    postAs(staff, "/api/invitations/{id}/accept", null, invitationId)
        .andExpect(jsonPath("$.status").value("ACCEPTED"));
    getAs(owner, "/api/company/staff").andExpect(jsonPath("$[0].userId").value(staff.id()));
    getAs(owner, "/api/company/invitations").andExpect(jsonPath("$.length()").value(1));
    getAs(staff, "/api/cleaner/orders/feed").andExpect(status().isForbidden());

    long orderId = createOrder(client, orderForm(hoursFromNow(20), "COMPANY", null, companyId));
    getAs(owner, "/api/company/orders?statuses=CREATED").andExpect(
        jsonPath("$[?(@.id == %d)]", orderId).exists());
    getAs(owner, "/api/company/orders/feed").andExpect(
        jsonPath("$[?(@.id == %d)]", orderId).doesNotExist());
    getAs(owner, "/api/company/orders/{id}/staff", orderId)
        .andExpect(jsonPath("$[0].busy").value(false));
    postAs(owner, "/api/company/orders/{id}/assign", Map.of("cleanerId", staff.id()), orderId)
        .andExpect(jsonPath("$.status").value("ACCEPTED"))
        .andExpect(jsonPath("$.companyId").value(companyId));
    getAs(owner, "/api/company/orders?statuses=ACCEPTED")
        .andExpect(jsonPath("$[?(@.id == %d)]", orderId).exists());
    postAs(owner, "/api/company/orders/{id}/unassign", null, orderId)
        .andExpect(jsonPath("$.status").value("CREATED"));

    getAs(null, "/api/companies/public").andExpect(
        jsonPath("$[?(@.id == %d)]", companyId).exists());
    getAs(null, "/api/companies/public/{id}", companyId)
        .andExpect(jsonPath("$.cleanersCount").value(1));

    postAs(admin, "/api/admin/companies/{id}/block", Map.of("reason", "Жалобы"), companyId)
        .andExpect(status().isOk());
    getAs(owner, "/api/company/staff").andExpect(status().isForbidden());
    postAs(admin, "/api/admin/companies/{id}/unblock", null, companyId)
        .andExpect(status().isOk());

    deleteAs(owner, "/api/company/staff/{id}", staff.id()).andExpect(status().isNoContent());
    getAs(owner, "/api/company/staff").andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void invitationCanBeDeclinedAndCompanyRejected() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser owner = newUser(Role.CLIENT);
    long companyId = read(postAs(owner, "/api/company/application", companyForm(owner)))
        .get("id").asLong();

    getAs(admin, "/api/admin/applications/companies/{id}", companyId)
        .andExpect(jsonPath("$.inn").value("01203201910045"));
    postAs(admin, "/api/admin/applications/companies/{id}/reject",
        Map.of("reason", "Нет лицензии"), companyId)
        .andExpect(jsonPath("$.rejectReason").value("Нет лицензии"));

    Map<String, Object> broken = companyForm(owner);
    broken.put("inn", "123");
    postAs(owner, "/api/company/application", broken).andExpect(status().isBadRequest());
  }

  @Test
  void companyAccountIsNotClientAndChangesOnlyContacts() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser owner = newUser(Role.CLIENT);
    TestUser otherOwner = newUser(Role.CLIENT);
    long orderId = createOrder(owner, orderForm(hoursFromNow(20), "ANY", null, null));
    for (TestUser user : List.of(owner, otherOwner)) {
      long companyId = read(postAs(user, "/api/company/application", companyForm(user)))
          .get("id").asLong();
      postAs(admin, "/api/admin/applications/companies/{id}/approve", null, companyId)
          .andExpect(status().isOk());
    }

    postAs(owner, "/api/orders", orderForm(hoursFromNow(30), "ANY", null, null))
        .andExpect(status().isForbidden());
    postAs(owner, "/api/cleaner/application", cleanerApplication(owner,
        LocalDate.of(1990, 1, 2), "10201199000001"))
        .andExpect(status().isForbidden());
    postAs(owner, "/api/orders/{id}/cancel", Map.of("reason", "Не нужно"), orderId)
        .andExpect(jsonPath("$.status").value("CANCELLED"));
    postAs(owner, "/api/company/invitations", Map.of("login", otherOwner.phone()))
        .andExpect(status().isConflict());

    putAs(owner, "/api/company/contacts", Map.of("contactPerson", "Анна",
        "contactPhone", "+996 700 12-34-56", "serviceArea", "Бишкек и Кант", "inn", "99999999999999"))
        .andExpect(jsonPath("$.contactPerson").value("Анна"))
        .andExpect(jsonPath("$.contactPhone").value("+996700123456"))
        .andExpect(jsonPath("$.inn").value("01203201910045"));
    putAs(admin, "/api/company/contacts", Map.of("contactPerson", "А", "contactPhone",
        "+996700123456", "serviceArea", "Б")).andExpect(status().isForbidden());
  }

  @Test
  void invitedUserDeclines() throws Exception {
    TestUser admin = newUser(Role.ADMIN);
    TestUser owner = newUser(Role.CLIENT);
    TestUser invited = newUser(Role.CLIENT);
    long companyId = read(postAs(owner, "/api/company/application", companyForm(owner)))
        .get("id").asLong();
    postAs(admin, "/api/admin/applications/companies/{id}/approve", null, companyId);
    long invitationId = read(postAs(owner, "/api/company/invitations",
        Map.of("login", invited.email()))).get("id").asLong();

    postAs(invited, "/api/invitations/{id}/decline", null, invitationId)
        .andExpect(jsonPath("$.status").value("DECLINED"));
    assertThat(read(getAs(invited, "/api/invitations")).size()).isZero();
  }

  private Map<String, Object> companyForm(TestUser owner) throws Exception {
    Map<String, Object> form = new HashMap<>();
    form.put("legalForm", "LLC");
    form.put("name", "Чистый дом");
    form.put("inn", "01203201910045");
    form.put("okpo", "30215478");
    form.put("registrationNumber", "123456-3301-ООО");
    form.put("legalAddress", "г. Бишкек, ул. Киевская, 95");
    form.put("directorName", "Иванов Иван");
    form.put("contactPerson", "Иван");
    form.put("contactPhone", owner.phone());
    form.put("serviceArea", "Бишкек");
    form.put("licenseNumber", "КЛ-1");
    form.put("licenseValidUntil", LocalDate.now().plusYears(1).toString());
    form.put("bankName", "Оптима Банк");
    form.put("bankAccount", "1090000123456789");
    form.put("bankBik", "109018");
    form.put("registrationCertificateFileId", upload(owner, "COMPANY_DOCUMENT"));
    form.put("licenseFileId", upload(owner, "COMPANY_DOCUMENT"));
    return form;
  }
}
