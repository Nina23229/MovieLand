package movieland.admin;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

// Ako je otpremljena slika veća od dozvoljenog (application.properties), vraća admina na listu naslova sa porukom.
// (admin.js to proverava i pre slanja, ovo je rezerva.)
@ControllerAdvice
public class UploadLimitAdvice {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooLarge(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", "The poster can be at most 5 MB. Nothing was saved.");
        return "redirect:/admin/titles";
    }
}
