package com.alpsbte.visit.paper.lang;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.Region;
import com.alpsbte.visit.paper.AlpsVisit;
import li.cinnazeyy.langlibs.core.LangLibAPI;
import li.cinnazeyy.langlibs.core.file.LanguageFile;
import li.cinnazeyy.langlibs.core.language.Language;
import li.cinnazeyy.langlibs.core.language.LanguageUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public class LangUtil extends LanguageUtil {
    /** Increase whenever keys are added, so LangLibs merges them into existing files. */
    private static final double LANG_VERSION = 1.0;

    private static LangUtil langUtilInstance;

    public static void init() {
        if (langUtilInstance != null) return;
        Plugin plugin = AlpsVisit.getPlugin();
        LangLibAPI.register(plugin, new LanguageFile[]{
                new LanguageFile(plugin, LANG_VERSION, Language.en_GB), // fallback
                new LanguageFile(plugin, LANG_VERSION, Language.de_DE, "de_AT", "de_CH", "de_LI"),
                new LanguageFile(plugin, LANG_VERSION, Language.fr_FR, "fr_CH"),
                new LanguageFile(plugin, LANG_VERSION, Language.it_IT, "it_CH")
        });
        langUtilInstance = new LangUtil();
    }

    public LangUtil() {
        super(AlpsVisit.getPlugin());
    }

    public static LangUtil getInstance() {
        return langUtilInstance;
    }

    public @NotNull String country(@NotNull CommandSender sender, @NotNull Country country) {
        return get(sender, country.langKey());
    }

    public @NotNull String region(@NotNull CommandSender sender, @NotNull Region region) {
        return get(sender, region.langKey());
    }

    /**
     * @return e.g. "Vienna, Austria" or "Liechtenstein"
     */
    public @NotNull String area(@NotNull CommandSender sender, @NotNull Area area) {
        String country = country(sender, area.country());
        return area.region() == null ? country : region(sender, area.region()) + ", " + country;
    }

    /**
     * @return the region name, or the country name if the area has no region
     */
    public @NotNull String areaShort(@NotNull CommandSender sender, @NotNull Area area) {
        return area.region() == null ? country(sender, area.country()) : region(sender, area.region());
    }
}
