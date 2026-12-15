package Ptilopsis.actions;

import Ptilopsis.cards.HashSalt;
import Ptilopsis.cards.SSHProtocol;
import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.powers.CipherGrowthPower.Kind;
import Ptilopsis.threads.ThreadNetwork;
import Ptilopsis.threads.effects.CipherThreadEffect;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.screens.CardRewardScreen;
import java.util.ArrayList;

/** Shared choice flow for activating a cipher effect or constructing its fixed thread. */
public final class CipherChoiceAction extends AbstractGameAction {
    public enum Mode { ACTIVATE, CONSTRUCT }

    private final Mode mode;
    private final AbstractPlayer player;
    private final AbstractRoom room;
    private final int total;
    private final int index;
    private final ArrayList<AbstractCard> choices = new ArrayList<>();
    private CardRewardScreen selection;

    public CipherChoiceAction(AbstractPlayer player, int count, Mode mode) {
        this(player, count, 0, AbstractDungeon.getCurrRoom(), mode);
    }

    private CipherChoiceAction(AbstractPlayer player, int total, int index, AbstractRoom room, Mode mode) {
        this.mode = mode;
        this.player = player;
        this.room = room;
        this.total = total;
        this.index = index;
        this.amount = total - index;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        if (!isSameCombat() || this.amount <= 0) {
            if (this.selection != null && this.selection == AbstractDungeon.cardRewardScreen
                    && this.choices.contains(this.selection.discoveryCard)) {
                this.selection.discoveryCard = null;
            }
            this.isDone = true;
            return;
        }
        if (AbstractDungeon.isScreenUp) { return; }
        if (this.selection == null) {
            if (this.mode == Mode.CONSTRUCT) {
                this.choices.add(ThreadEffectCard.cipherThread(Kind.ENCRYPTION, false));
                this.choices.add(ThreadEffectCard.cipherThread(Kind.DECRYPTION, false));
            } else {
                this.choices.add(new ThreadEffectCard(ThreadEffectCard.Effect.ENCRYPTION, 1));
                this.choices.add(new ThreadEffectCard(ThreadEffectCard.Effect.DECRYPTION, 1));
            }
            for (AbstractCard card : this.choices) { card.applyPowers(); }
            this.selection = AbstractDungeon.cardRewardScreen;
            String prompt = CardCrawlGame.languagePack.getCardStrings(
                    this.mode == Mode.ACTIVATE ? HashSalt.ID : SSHProtocol.ID).EXTENDED_DESCRIPTION[0]
                    + " (" + (this.index + 1) + "/" + this.total + ")";
            this.selection.customCombatOpen(this.choices, prompt, false);
            return;
        }

        this.isDone = true;
        if (this.selection != AbstractDungeon.cardRewardScreen) { return; }
        AbstractCard selected = this.selection.discoveryCard;
        if (!this.choices.contains(selected)) { return; }
        this.selection.discoveryCard = null;
        if (this.mode == Mode.CONSTRUCT) {
            Kind kind = selected.type == AbstractCard.CardType.ATTACK ? Kind.ENCRYPTION : Kind.DECRYPTION;
            ThreadNetwork.forPlayer(this.player).installReadOnly(new CipherThreadEffect(kind, false));
        } else {
            AbstractMonster target = selected.type == AbstractCard.CardType.ATTACK
                    ? AbstractDungeon.getMonsters().getRandomMonster(null, true, AbstractDungeon.cardRandomRng) : null;
            // Activation uses the existing output/growth implementation, without another card play.
            selected.use(this.player, target);
        }
        if (this.index + 1 < this.total) {
            addToBot(new CipherChoiceAction(this.player, this.total, this.index + 1, this.room, this.mode));
        }
    }

    private boolean isSameCombat() {
        return this.player == AbstractDungeon.player && !this.player.isDeadOrEscaped()
                && AbstractDungeon.currMapNode != null && AbstractDungeon.getCurrRoom() == this.room
                && this.room.phase == AbstractRoom.RoomPhase.COMBAT
                && !this.room.monsters.areMonstersBasicallyDead();
    }
}
