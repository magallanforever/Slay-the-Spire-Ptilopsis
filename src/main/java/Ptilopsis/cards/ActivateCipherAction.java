package Ptilopsis.cards;

import Ptilopsis.powers.CipherGrowthPower.Kind;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import java.util.List;

final class ActivateCipherAction extends AbstractGameAction {
    private final AbstractPlayer player;
    private final Kind kind;

    ActivateCipherAction(AbstractPlayer player, Kind kind, int remaining) {
        this.player = player;
        this.kind = kind;
        this.amount = remaining;
    }

    @Override
    public void update() {
        if (this.isDone) {
            return;
        }
        this.isDone = true;
        if (this.player.isDeadOrEscaped() || this.amount <= 0) {
            return;
        }
        ThreadEffectCard.Effect effect = ThreadEffectCard.Effect.DECRYPTION;
        AbstractMonster target = null;
        if (this.kind == Kind.ENCRYPTION) {
            List<AbstractMonster> living = AbstractPtilopsisCard.livingEnemies();
            if (living.isEmpty()) {
                return;
            }
            target = living.get(AbstractDungeon.cardRandomRng.random(0, living.size() - 1));
            effect = ThreadEffectCard.Effect.ENCRYPTION;
        }
        new ThreadEffectCard(effect, 1).use(this.player, target);
        // The token queues its effect and growth before the next activation reads combat state.
        if (this.amount > 1) {
            addToBot(new ActivateCipherAction(this.player, this.kind, this.amount - 1));
        }
    }
}
