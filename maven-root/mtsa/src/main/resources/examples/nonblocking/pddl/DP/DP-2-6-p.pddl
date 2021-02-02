(define
  (problem Goal)
  (:domain DirectedController)
  (:init
    (at $0 $Monitor-0)
    (at $0 $Philosopher-0)
    (at $0 $Monitor-1)
    (at $0 $Philosopher-1)
    (at $0 $Fork-0)
    (at $0 $Fork-1)
  )
  (:goal
    (and
      (status event)
      (hoop $Monitor-0)
      (hoop $Philosopher-0)
      (hoop $Monitor-1)
      (hoop $Philosopher-1)
      (hoop $Fork-0)
      (hoop $Fork-1)
    )
  )
)
