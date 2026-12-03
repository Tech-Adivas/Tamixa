/**
 * The ♥ on a story card, for signed-in users only (signed out it is not shown): tap to keep the story in "My
 * favourites" (favouritesStore.ts), tap again to take it out. It sits over the card's top-right corner, beside (not
 * inside) the card's own button. Styles: favourites.css.
 */
import { Heart } from "lucide-react";
import { useFavourites, type FavouriteStory } from "./favouritesStore";
import "./favourites.css";

export function FavouriteHeart({ story }: { story: FavouriteStory }) {
  const { signedIn, isFavourite, toggle } = useFavourites();
  if (!signedIn) return null;
  const on = isFavourite(story.key);
  return (
    <button
      type="button"
      className={`fav-heart${on ? " is-on" : ""}`}
      aria-pressed={on}
      aria-label={
        on
          ? `Remove ${story.title} from favourites`
          : `Add ${story.title} to favourites`
      }
      title={on ? "Remove from favourites" : "Add to favourites"}
      onClick={() => void toggle(story)}
    >
      <Heart size={20} fill={on ? "currentColor" : "none"} aria-hidden />
    </button>
  );
}
