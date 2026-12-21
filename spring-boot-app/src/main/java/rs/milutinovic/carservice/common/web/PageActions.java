package rs.milutinovic.carservice.common.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Turns a broken business rule into a message on the page instead of an error page.
 */
public final class PageActions {

    private PageActions() {
    }

    /** For a button or small form that redirects afterwards: the result is shown as a flash message. */
    public static boolean run(RedirectAttributes redirect, String successMessage, Runnable action) {
        boolean done = attempt(() -> {
            action.run();
            return true;
        }, message -> redirect.addFlashAttribute("errorMessage", message)).isPresent();
        if (done) {
            redirect.addFlashAttribute("successMessage", successMessage);
        }
        return done;
    }

    /** For a form page: empty means "show the form again", with the errors in {@code binding}. */
    public static <T> Optional<T> submit(BindingResult binding, Supplier<T> action) {
        return binding.hasErrors() ? Optional.empty() : attempt(action, message -> binding.reject("rule", message));
    }

    private static <T> Optional<T> attempt(Supplier<T> action, Consumer<String> onError) {
        try {
            return Optional.of(action.get());
        } catch (ResourceNotFoundException | DuplicateResourceException | InvalidStateException e) {
            onError.accept(e.getMessage());
        } catch (DataIntegrityViolationException e) {
            onError.accept("This is not possible because of other records: a value is already in use, or something still depends on it");
        }
        return Optional.empty();
    }
}
