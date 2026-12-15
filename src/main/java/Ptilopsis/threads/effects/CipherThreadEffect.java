package Ptilopsis.threads.effects;

import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.powers.CipherGrowthPower.Kind;
import Ptilopsis.threads.ThreadCardPlayback;
import Ptilopsis.threads.ThreadFunction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import java.util.Collections;
import java.util.List;

/** Fixed tokens, ready for future cards to install through INSTALL_READ_ONLY. */
public final class CipherThreadEffect implements ThreadFunction {
    private final Kind kind;
    private final boolean upgraded;
    private final ThreadCardPlayback playback = new ThreadCardPlayback();

    public CipherThreadEffect(Kind kind, boolean upgraded) {
        this.kind = kind;
        this.upgraded = upgraded;
    }

    private AbstractCard token() {
        return ThreadEffectCard.cipherThread(this.kind, this.upgraded);
    }

    @Override
    public CipherThreadEffect copy() {
        return new CipherThreadEffect(this.kind, this.upgraded);
    }

    @Override
    public String getDisplayName() {
        return token().name;
    }

    @Override
    public List<AbstractCard> makePreviewCards() {
        return Collections.singletonList(token());
    }

    @Override
    public List<AbstractCard> makeDestructPreviewCards() {
        return Collections.singletonList(token());
    }

    @Override
    public void triggerDestructEffect(AbstractPlayer player) {
        this.playback.playDestruction(player, makeDestructPreviewCards());
    }

    @Override
    public String getPreviewNote() {
        if (!token().upgraded) { return ""; }
        return Settings.language == Settings.GameLanguage.ZHS
                ? "已升级：初始值增加 3，保留本场战斗成长。"
                : "Upgraded: initial value increased by 3, keeping growth from this combat.";
    }

    @Override
    public void atEndOfTurn(AbstractPlayer player) {
        this.playback.play(player, makePreviewCards());
    }

    @Override
    public boolean isReplayPending(AbstractPlayer player) {
        return this.playback.isPending(player);
    }
}
