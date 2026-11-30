# [module-4.1] Distributed Computing - Introduction

Version: v1.0.1 (20260504)  
Programmazione Concorrente e Distribuita  
Ingegneria e Scienze Informatiche - UNIBO  
a.a. 2025/2026  
Prof. Alessandro Ricci

*Conversion note: original slide order and wording retained; repeated footers removed. Figure descriptions are transcriptions of the visuals. Apparent notation errors in the source are retained.*

## 2. TEXTBOOK REFERENCE

- This slides contain notes taken from “Elements of Distributed Computing”, Vijay K. Garg
  - chapter 1, 2, 3

## 3. DISTRIBUTED SYSTEMS

> Distributed Systems: You know you have one when the crash of a computer you've never heard of stops you from getting any work done. — Leslie Lamport

## 4. DISTRIBUTED SYSTEMS

- Distributed Systems
  - computers that contain multiple processors connected by a communication network
- Why distributed systems (vs parallel systems)
  - scalability
  - modularity and heterogeneity
  - data sharing
  - resource sharing
  - geographical structure
  - reliability
  - low cost
- Why not only distributed systems (vs. parallel systems)
  - efficiency
    - updating memory is still faster than sending a msg

## 5. KEY CHARACTERISTICS & CHALLENGES

- Absence of a shared clock
  - it is impossible to sync clocks of different processors due to uncertainty in communication delay
    - physical clocks cannot be used for sync
- Absence of a shared memory
  - it is impossible for one processor to know the global state of the system
  - it is difficult to observe any global prop
- Absence of an accurate failure detection
  - in async distributed systems (=no upper bound on msg communication time) it is impossible to distinguish between a slow processor or failed processor

## 6. CHALLENGES: CONSISTENCY VS. AVAILABILITY

- CAP Theorem [Brewer 2000]
  - any networked shared-data system can have at most two of three desirable properties:
    - consistency (C) equivalent to having a single up-to-date copy of the data;
    - high availability (A) of that data (for updates); and
    - tolerance to network partitions (P).
- Simple example - consider 2 nodes on opposite sides of a partition
  - allowing at least one node to update state will cause the nodes to become inconsistent, thus forfeiting C
  - likewise, if the choice is to preserve consistency, one side of the partition must act as if it is unavailable, thus forfeiting A.
  - only when nodes communicate it is possible to preserve both consistency and availability, thereby forfeiting P

(E. Brewer, "CAP Twelve Years Later: How the “Rules” Have Changed", IEEE Computer, Feb 2012)

(E. Brewer, “Towards Robust Distributed Systems,” Proc. 19th Ann. ACM Symp. Principles of Distributed Computing (PODC 00), ACM)

## 7. LATENCIES

- In its classic interpretation, the CAP theorem ignores latency, although in practice, latency and partitions are deeply related
- Operationally, the essence of CAP takes place during a timeout, a period when the program must make a fundamental decision - the partition decision:
  - cancel the operation and thus decrease availability, or
  - proceed with the operation and thus risk inconsistency
- Thus, pragmatically, a partition is a time bound on communication
  - failing to achieve consistency within the time bound implies a partition and thus a choice between C and A for this operation
- These concepts capture the core design issue with regard to latency: are two sides moving forward without communication?

(E. Brewer, "CAP Twelve Years Later: How the “Rules” Have Changed", IEEE Computer, Feb 2012)

## 8. “CANONICAL” DISTRIBUTED SYSTEMS PROGRAMMING MODEL

- Basic programming model
  - applications as sets of heavyweight processes that communicate by exchanging messages through channels
  - each process can have multiple threads, communicating through shared memory
- Models based on “traditional” programming paradigms
  - examples
    - procedural
  - remote procedure call
    - object-oriented
  - distributed object computing
  - remote method invocation
  - implemented by middleware
    - e.g. CORBA, Java RMI

## 9. LIMITS OF TRADITIONAL PARADIGMS

- Distributed computing call for dealing with aspects that cannot be abstracted away
  - the idea of applying traditional OOP to distributed computing abstracting from distribution (transparency) does not work
  - see “A Note on Distributed Computing” by Jim Waldo et all (1994)
- Beyond traditional paradigms
  - towards approaches based on decentralisation of control & asynchronous interaction models
  - (asynchronous) message passing models
    - actor paradigm applied to distributed systems
    - message-oriented middleware (MOM)

## 10. FROM AN ARCHITECTURE & SW ENGINEERING PERSPECTIVE

- Service-oriented architectures & computing
  - services, microservices
  - relationship with domain-driven design
- Event-driven architectures
  - event-driven microservices
  - stream-based architectures
- Cloud-based architectures & computing
  - large-scale systems, scalability

## 11. ASPECTS CONSIDERED HERE

- Models of distributed computation
  - events
- Some main distributed algorithms
  - coordination, observation, control

## 12. MODELING DISTRIBUTED COMPUTATIONS

- Distributed computation model
  - loosely coupled set of processes sending messages through unidirectional channels
    - infinite buffer, error free
    - no assumption on the ordering of the messages
    - any message sent => arbitrary but finite delay
  - state of the channel
    - sequence of messages sent not yet received
- Assumption
  - asynchronous distributed systems

**Figure / table transcription:**

Channels: P₁ → P₂, P₂ → P₁, P₂ → P₃, P₃ → P₁.

![Original slide 12 diagram](module-4.1-assets/slide-12.png)

## 13. PROCESSES: STATES, EVENTS

- Process model
  - set of states, initial condition and a set of events
  - each event may change state of the process and the state of 1 channel incident to that process
- The behaviour of each process can be described visually with state transition diagrams

**Figure / table transcription:**

P₁: initial s₁ → s₂ (send token to P₂), s₂ → s₁ (receive token from P₂). P₂: initial t₁ → t₂ (receive token from P₁), t₂ → t₁ (send token to P₁).

![Original slide 13 diagram](module-4.1-assets/slide-13.png)

## 14. EVENT VS. STATE MODELS

- Depending on the applications, it could be that an application is modelled more naturally in terms of events, not states event diagram state diagram

**Figure / table transcription:**

Event diagram: x := x+2 → send(x) → x := x−1; y := y+3 → receive(y) → y := 2*y. The send precedes the receive. State diagram (pc, value): x: (0,1) → (1,3) → (2,3) → (3,2); y: (0,1) → (1,4) → (2,3) → (3,6).

![Original slide 14 diagram](module-4.1-assets/slide-14.png)

## 15. MAIN MODELS

- Interleaving model of computation
  - assuming a total order among the events
- Happened-before model
  - assuming partial orders, with a total order for events related to the same process
- Potential causality model
  - no assumption even for single process composed by more than one thread

## 16. HAPPENED BEFORE MODEL

- Lamport observation:
  - in a true distributed system only partial orders among events can be defined, using the happened before relation
- Model
  - process Pi => generates a sequence of local states and events: si,0 ei,1 si,1 ei,1 ... ei,l-1 si,l
  - The happened before relation → is the smallest relation that satisfies:
    - (e ⋞ f) or (e ↝ f) ⇒ e → f
    - if ∃ g: (e → g) and (g → f) ⇒ (e → f)
  - where
    - ⋞ = immediately-precedes relation, defined between events of the same process
  - e ⋞ f if e immediately precedes f in the sequence of events at Pi
    - ↝ = remotely-precedes relation
  - e ↝ f (where e is at Pi e f is at Pj) if e is the send event of a message and f the receive event of the same message

## 17. RUN IN A HAPPENED-BEFORE MODEL

- A run or computation in a happened before model is defined as a tuple (E,→) where E is the set of all events and → is a partial order on events in E such that all events within a single process are totally ordered.
- e → f iff it contains a directed path from the event e to f
- If two events are not related by the → then they concurrent: e || f = not (e → f) and not (f → e) happened-before diagram

**Figure / table transcription:**

Local chains: e₁–e₅, f₁–f₅, g₁–g₄. Message edges: e₂ → f₅, e₃ → f₃, f₄ → g₄.

![Original slide 17 diagram](module-4.1-assets/slide-17.png)

## 18. POTENTIAL CAUSALITY MODEL

- Happened before => total order among events inside the same process.
  - however it is not true that all of these events have cause/effect relationship
  - causality relation is a partial order between events within the same process.
  - Often difficult or expensive to determine, then we consider the potential causality relation
- Potential causality relation →p on the event set = smallest relation satisfying:
  - if an event e potentially causes another event f on the same process, then e →p f
  - if e is a send of a message, and f the corresponding receive, then e →p f
  - if e →p f and f →p g, then e →p g
- If two events are not related by the →p then they are called independent

## 19. EXAMPLES

- A process receives 2 messages from different ports and updates different objects based on these 2 messages
  - the receives of these messages do not potentially cause each other, although one may have happened before the other
- A process based on 2 threads that access mutually disjoint sets of objects

## 20. POTENTIAL CAUSALITY DIAGRAM

- A potential causality diagram is defined as a partially ordered set  (E, →p) where E is the set of all events in the system and →p is the potential causality relation.
- Given a (E, →p), a (E,→) is consistent with it if  →p ⊆ →
- A potential causality diagram is equivalent to the set of happened before diagrams that are consistent with it potential causality diagram

**Figure / table transcription:**

P₁ branches: e₁ → e₂ → e₄ → e₅ and e₁ → e₃ → e₅. P₃ branches: g₁ → g₂ → g₄ and g₁ → g₃ → g₄. P₂ has f₁ through f₅ in order. Message edges: e₂ → f₅, e₃ → f₃, f₄ → g₄.

![Original slide 20 diagram](module-4.1-assets/slide-20.png)

## 21. MODELS COMPARISON

- These models can be used for capturing the behaviour of a distributed program
  - a distributed program can be viewed as a set of potential causality diagrams that it can generate.
  - a potential causality diagram in turn is equivalent to a set of happened before diagrams.
  - each happened before is equivalent to a set of global sequences of events (or states)
- Which of these models is appropriate depends on the application for which the model is being used

**Figure / table transcription:**

| Model | Basis | Type |
| --- | --- | --- |
| Interleaving | Physical time | Total order on all events |
| Happened before | Logical order | Total order on one process |
| Potential causality | Causality | Partial order on a process |

## 22. EXAMPLES

- Verification of distributed program
  - to prove certain properties, the interleaved is OK
- If we want to capture the behaviour and check if some property became true in it (we have to observe it), then the appropriate model is happened before
- because a global sequence cannot be observed
- Distributed debugging
  - we want to capture the behaviour, asking whether some global property could have become true in a behaviour of that program, then it is our advantage to capture only partial orders corresponding to potential causality

## 23. FROM MODEL TO MECHANISMS

- Mechanisms to implement the happened-before model
  - Logical Clocks
  - Vector Clocks

## 24. LOGICAL CLOCKS

- Logical clocks (Lamport 1978)
  - tracking the happened before relation
    - giving a total order that could have happened instead of the total order that did happened.
- Def:
  - A logical clock C is a function of each process Pi assigning a number Ci(a) to any event a of the process such that the Clock Condition holds: ∀ a ∈ Pi, b ∈ Pj : if a → b then Ci(a) &lt; Cj(b)
- It is easy to see that the  Clock Condition is satisfied if the following two conditions holds:
  - if a, b ∈ Pi  and a → b, then Ci(a) &lt; Ci(b)
  - if a = send(m) by Pi  and b = receipt of m ∈ Pi then Ci(a) &lt; Cj(b)

Leslie Lamport. 1978. Time, clocks, and the ordering of events in a distributed system. Commun. ACM 21, 7 (July 1978), 558-565. DOI=http://dx.doi.org/10.1145/359545.359563

## 25. IMPLEMENTATION

- Using a counter C for each process
- Implementing the two rules
  - (1) Each process increments the counter C between any 2 successive events
  - (2) If event a is the sending of a message m by process Pi, then the message m contains a timestamp Tm= Ci(a).
  - (3) Upon receiving a message m with Tm, process Pj sets Cj to max(Cj, Tm) (and then increment the counter according to rule (1))

## 26. LOGICAL CLOCKS: LIMITATIONS

- With logical clocks ∀ a, b : a → b ⇒ C(a) &lt; C(b) but not viceversa, that is it is not true that: ∀ a, b: C(a) &lt; C(b) ⇒ s → t
- An approach that overcomes this limitation: vector clocks (Fidge 1988)(Mattern 1988)

Colin J. Fidge (February 1988). "Timestamps in Message-Passing Systems That Preserve the Partial Ordering"(PDF). In K. Raymond (ed.). Proc. of the 11th Australian Computer Science Conference (ACSC'88). pp. 56–66

Mattern, F. (October 1988), "Virtual Time and Global States of Distributed Systems", in Cosnard, M. (ed.), Proc. Workshop on Parallel and Distributed Algorithms, Chateau de Bonas, France: Elsevier, pp. 215–226

## 27. VECTOR CLOCKS

- A vector clock is a function assigning a vector VC of size k to each event a that: ∀ a, b: a → b ⇔ VC(a) &lt; VC(b) where given 2 vectors v, w
    - v &lt; w means ∀ k ∈ [1..N], v[k] <= w[k] and ∃ j ∈ [1..N] | v[i] &lt; w[j]
    - v <= w means (v &lt; w) || (v = w)
- Example
  - 3 processes A, B, C

**Figure / table transcription:**

Three-process example (A, B, C): the diagram marks cause, effect and independent regions. Vector timestamps are shown at each event; see original figure below.

![Original slide 27 diagram](module-4.1-assets/slide-27.png)

## 28. IMPLEMENTATION

- Using a vector V of counters for each process P (vector size = number of processes)
  - Each process Pi increments the counter V[i] between any 2 successive events
  - If event a is the sending of a message m by process Pi, then the message m contains the vector clock V = Vi(a) (as a timestamp).
  - Upon receiving a message m with a vector clock V, process Pj sets each Vj[i] to be max(Vj[i], V[i]), for each element i.
