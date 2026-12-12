package Ptilopsis.actions;

import Ptilopsis.cards.Silence;
import Ptilopsis.threads.ThreadNetwork;
import Ptilopsis.threads.effects.CardThreadFunction;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.powers.watcher.MasterRealityPower;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import java.util.ArrayList;
import java.util.List;

public class SilenceDraftAction extends AbstractGameAction {
    private final AbstractPlayer player;
    private final List<AbstractCard> selectedCards = new ArrayList<>();
    private boolean opened;

    public SilenceDraftAction(AbstractPlayer player) {
        this.player = player;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) {
            return;
        }
        if (this.player != AbstractDungeon.player || this.player.isDeadOrEscaped()
                || AbstractDungeon.getCurrRoom().phase != AbstractRoom.RoomPhase.COMBAT
                || AbstractDungeon.getMonsters().areMonstersBasicallyDead()) {
            if (this.opened) {
                AbstractDungeon.cardRewardScreen.discoveryCard = null;
            }
            this.isDone = true;
            return;
        }
        if (AbstractDungeon.isScreenUp) {
            return;
        }
        if (this.opened) {
            AbstractCard selected = AbstractDungeon.cardRewardScreen.discoveryCard;
            AbstractDungeon.cardRewardScreen.discoveryCard = null;
            this.opened = false;
            if (selected == null) {
                this.isDone = true;
                return;
            }
            this.selectedCards.add(selected);
            if (this.selectedCards.size() == 2) {
                ThreadNetwork.forPlayer(this.player).installNewMutable(new CardThreadFunction(this.selectedCards));
                this.isDone = true;
                return;
            }
        }

        ArrayList<AbstractCard> choices = rollChoices();
        if (choices.isEmpty()) {
            this.isDone = true;
            return;
        }
        if (this.player.hasPower(MasterRealityPower.POWER_ID)) {
            for (AbstractCard card : choices) {
                card.upgrade();
            }
        }
        String prompt = CardCrawlGame.languagePack.getCardStrings(Silence.ID).EXTENDED_DESCRIPTION[0]
                + " (" + (this.selectedCards.size() + 1) + "/2)";
        AbstractDungeon.cardRewardScreen.customCombatOpen(choices, prompt, false);
        this.opened = true;
    }

    private static ArrayList<AbstractCard> rollChoices() {
        List<AbstractCard> candidates = CombatCardPool.collect(card ->
                (card.rarity == AbstractCard.CardRarity.COMMON || card.rarity == AbstractCard.CardRarity.UNCOMMON
                        || card.rarity == AbstractCard.CardRarity.RARE)
                        && (card.type == AbstractCard.CardType.ATTACK || card.type == AbstractCard.CardType.SKILL
                        || card.type == AbstractCard.CardType.POWER)
                        && !card.hasTag(AbstractCard.CardTags.HEALING));
        ArrayList<AbstractCard> choices = new ArrayList<>();
        while (choices.size() < 3 && !candidates.isEmpty()) {
            choices.add(candidates.remove(AbstractDungeon.cardRandomRng.random(candidates.size() - 1)).makeCopy());
        }
        return choices;
    }
}
