package rs.milutinovic.carservice.workorder;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.account.*;
import rs.milutinovic.carservice.mechanic.*;

/** H2 demonstration only. Existing Module 1 logins and customer fixtures are preserved. */
@Component @Profile("h2") @RequiredArgsConstructor
public class Module3DemoData {
    private final UserAccountRepository accounts;
    private final MechanicRepository mechanics;
    private final MechanicIdentityRepository identities;
    private final PasswordEncoder encoder;
    @Order(100) @EventListener(ApplicationReadyEvent.class) @Transactional
    public void seed() {
        seed("tech1@example.com","Amir",false);
        seed("tech2@example.com","Mei",true);
    }
    private void seed(String email,String first,boolean inspect) {
        if(identities.findByEmailIgnoreCase(email).isPresent()) return;
        if(accounts.findByEmailIgnoreCase(email).isPresent()) return;
        accounts.save(UserAccount.builder().email(email).passwordHash(encoder.encode("mechanic123"))
            .role(Role.SERVICE_ADVISOR).build());
        var linked=identities.findAll().stream().map(i -> i.getMechanic().getId()).collect(java.util.stream.Collectors.toSet());
        Mechanic m=mechanics.findAll().stream().filter(x -> x.isActive() && x.getSpecialization()==Specialization.GENERAL && !linked.contains(x.getId()))
            .min(java.util.Comparator.comparing(Mechanic::getId)).orElseGet(() -> mechanics.save(Mechanic.builder().firstName(first).lastName("Module3 Demo").specialization(Specialization.GENERAL).active(true).build()));
        MechanicIdentity i=new MechanicIdentity();i.setEmail(email);i.setMechanic(m);i.setCanInspect(inspect);identities.save(i);
    }
}
