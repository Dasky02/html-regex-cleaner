package org.example;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RegularniVyrazi {
    //obsahuje redularni vyraz v inputu jesden znak z celeho retezce
    public static boolean obsahuje(String text, String vzor) {

        Pattern p = Pattern.compile(vzor);
        Matcher m = p.matcher(text);
        return m.find();
    }

    public static boolean vyhovuje(String text, String vzor) {

        Pattern p = Pattern.compile(vzor);
        Matcher m = p.matcher(text);
        return m.matches();
    }

}