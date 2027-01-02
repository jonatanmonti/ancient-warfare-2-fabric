package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What a single player knows and is researching. Immutable, every change returns a new instance.
 */
public record PlayerResearch(List<Identifier> completed, List<Identifier> queue, Optional<Identifier> current, int progress) {

	public static final PlayerResearch EMPTY = new PlayerResearch(List.of(), List.of(), Optional.empty(), 0);

	public static final Codec<PlayerResearch> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.listOf().optionalFieldOf("completed", List.of()).forGetter(PlayerResearch::completed),
			Identifier.CODEC.listOf().optionalFieldOf("queue", List.of()).forGetter(PlayerResearch::queue),
			Identifier.CODEC.optionalFieldOf("current").forGetter(PlayerResearch::current),
			Codec.INT.optionalFieldOf("progress", 0).forGetter(PlayerResearch::progress)
	).apply(i, PlayerResearch::new));

	public boolean hasCompleted(Identifier goal) {
		return completed.contains(goal);
	}

	/** Whether the goal can be added to the end of the queue. */
	public boolean canQueue(Identifier goal, Registry<ResearchGoal> goals) {
		Set<Identifier> known = new HashSet<>(completed);
		known.addAll(queue);
		current.ifPresent(known::add);
		return !known.contains(goal) && goals.containsKey(goal) && hasDependencies(goal, known, goals, new HashSet<>());
	}

	public PlayerResearch enqueue(Identifier goal, Registry<ResearchGoal> goals) {
		if (!canQueue(goal, goals)) {
			return this;
		}
		List<Identifier> newQueue = new ArrayList<>(queue);
		newQueue.add(goal);
		return new PlayerResearch(completed, List.copyOf(newQueue), current, progress);
	}

	/** Removes the goal, and every queued goal that needed it. */
	public PlayerResearch dequeue(Identifier goal, Registry<ResearchGoal> goals) {
		if (!queue.contains(goal)) {
			return this;
		}
		PlayerResearch result = new PlayerResearch(completed, List.of(), current, progress);
		for (Identifier queued : queue) {
			if (!queued.equals(goal)) {
				result = result.enqueue(queued, goals);
			}
		}
		return result;
	}

	/** Starts the first goal of the queue. */
	public PlayerResearch startNext() {
		if (current.isPresent() || queue.isEmpty()) {
			return this;
		}
		return new PlayerResearch(completed, queue.subList(1, queue.size()), Optional.of(queue.getFirst()), 0);
	}

	/** Adds work to the current goal, and completes it when that was enough. */
	public PlayerResearch work(int ticks, Registry<ResearchGoal> goals) {
		if (current.isEmpty()) {
			return this;
		}
		ResearchGoal goal = goals.getValue(current.get());
		if (goal == null) {
			// The goal was removed from the data pack.
			return new PlayerResearch(completed, queue, Optional.empty(), 0);
		}
		if (progress + ticks >= goal.time()) {
			return learn(current.get());
		}
		return new PlayerResearch(completed, queue, current, progress + ticks);
	}

	/** Completes a goal right away, whether it was queued, being researched or neither. */
	public PlayerResearch learn(Identifier goal) {
		if (hasCompleted(goal)) {
			return this;
		}
		List<Identifier> newCompleted = new ArrayList<>(completed);
		newCompleted.add(goal);
		boolean wasCurrent = current.filter(goal::equals).isPresent();
		return new PlayerResearch(
				List.copyOf(newCompleted),
				queue.stream().filter(queued -> !queued.equals(goal)).toList(),
				wasCurrent ? Optional.empty() : current,
				wasCurrent ? 0 : progress);
	}

	/** Has to be learned again. What was going to be researched after it has to wait too. */
	public PlayerResearch forget(Identifier goal, Registry<ResearchGoal> goals) {
		if (!hasCompleted(goal)) {
			return this;
		}
		PlayerResearch result = new PlayerResearch(completed.stream().filter(known -> !known.equals(goal)).toList(), List.of(), current, progress);
		for (Identifier queued : queue) {
			result = result.enqueue(queued, goals);
		}
		return result;
	}

	private static boolean hasDependencies(Identifier id, Set<Identifier> known, Registry<ResearchGoal> goals, Set<Identifier> visited) {
		ResearchGoal goal = goals.getValue(id);
		if (goal == null) {
			return false;
		}
		for (Identifier dependency : goal.dependencies()) {
			if (visited.add(dependency) && (!known.contains(dependency) || !hasDependencies(dependency, known, goals, visited))) {
				return false;
			}
		}
		return true;
	}
}
