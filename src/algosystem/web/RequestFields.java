package algosystem.web;

import algosystem.core.ValidationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Typed and checked access to the fields of a JSON object. */
final class RequestFields {

    private final Map<?, ?> values;

    /** @param allowed names of all known fields, anything else is rejected */
    RequestFields(Object json, String field, Set<String> allowed) {
        if (!(json instanceof Map<?, ?> map)) {
            throw new ValidationException(field, "error.objectExpected");
        }
        for (Object name : map.keySet()) {
            if (!allowed.contains(name)) {
                throw new ValidationException(field, "error.unknownField");
            }
        }
        values = map;
    }

    boolean has(String name) {
        return values.get(name) != null;
    }

    /** Raw value, checked by the caller. */
    Object object(String name) {
        return values.get(name);
    }

    String text(String name, String errorKey) {
        if (values.get(name) instanceof String text) {
            return text;
        }
        throw new ValidationException(name, errorKey);
    }

    boolean flag(String name) {
        if (values.get(name) instanceof Boolean flag) {
            return flag;
        }
        throw new ValidationException(name, "error.flag");
    }

    int number(String name, int min, int max, String errorKey, Object... errorValues) {
        return toInt(values.get(name), name, min, max, errorKey, errorValues);
    }

    List<Object> list(String name, int minCount, int maxCount, String errorKey, Object... errorValues) {
        if (values.get(name) instanceof List<?> list && list.size() >= minCount && list.size() <= maxCount) {
            return new ArrayList<>(list);
        }
        throw new ValidationException(name, errorKey, errorValues);
    }

    List<Integer> numbers(String name, int minCount, int maxCount, int min, int max,
                          String errorKey, Object... errorValues) {
        List<Integer> numbers = new ArrayList<>();
        for (Object item : list(name, minCount, maxCount, errorKey, errorValues)) {
            numbers.add(toInt(item, name, min, max, errorKey, errorValues));
        }
        return numbers;
    }

    private static int toInt(Object value, String name, int min, int max, String errorKey, Object... errorValues) {
        if (value instanceof Long number && number >= min && number <= max) {
            return number.intValue();
        }
        throw new ValidationException(name, errorKey, errorValues);
    }
}
