// Package pq provides a small generic priority queue.
//
// It uses the same sift steps as container/heap, but keeps the items in a
// typed slice, so a push or a pop does not convert the item to an interface.
package pq

// Queue gives its items in the order that the less function defines.
type Queue[T any] struct {
	items []T
	less  func(a, b T) bool
}

func New[T any](less func(a, b T) bool) *Queue[T] {
	return &Queue[T]{less: less}
}

func (q *Queue[T]) Len() int {
	return len(q.items)
}

func (q *Queue[T]) Push(value T) {
	q.items = append(q.items, value)
	child := len(q.items) - 1
	for child > 0 {
		parent := (child - 1) / 2
		if !q.less(q.items[child], q.items[parent]) {
			break
		}
		q.items[child], q.items[parent] = q.items[parent], q.items[child]
		child = parent
	}
}

func (q *Queue[T]) Pop() T {
	last := len(q.items) - 1
	q.items[0], q.items[last] = q.items[last], q.items[0]
	parent := 0
	for {
		child := 2*parent + 1
		if child >= last {
			break
		}
		if right := child + 1; right < last && q.less(q.items[right], q.items[child]) {
			child = right
		}
		if !q.less(q.items[child], q.items[parent]) {
			break
		}
		q.items[parent], q.items[child] = q.items[child], q.items[parent]
		parent = child
	}
	top := q.items[last]
	var zero T
	q.items[last] = zero
	q.items = q.items[:last]
	return top
}
