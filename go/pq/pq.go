// Package pq provides a small generic priority queue on top of container/heap.
package pq

import "container/heap"

// Queue gives its items in the order that the less function defines.
type Queue[T any] struct {
	items items[T]
}

func New[T any](less func(a, b T) bool) *Queue[T] {
	return &Queue[T]{items[T]{less: less}}
}

func (q *Queue[T]) Len() int {
	return q.items.Len()
}

func (q *Queue[T]) Push(value T) {
	heap.Push(&q.items, value)
}

func (q *Queue[T]) Pop() T {
	return heap.Pop(&q.items).(T)
}

type items[T any] struct {
	values []T
	less   func(a, b T) bool
}

func (s *items[T]) Len() int           { return len(s.values) }
func (s *items[T]) Less(i, j int) bool { return s.less(s.values[i], s.values[j]) }
func (s *items[T]) Swap(i, j int)      { s.values[i], s.values[j] = s.values[j], s.values[i] }
func (s *items[T]) Push(value any)     { s.values = append(s.values, value.(T)) }

func (s *items[T]) Pop() any {
	last := len(s.values) - 1
	value := s.values[last]
	s.values = s.values[:last]
	return value
}
