import rain from '../../samples/demo-rain.mp4'
import sea from '../../samples/demo-sea.mp4'
import night from '../../samples/demo-night.mp4'
import rainText from '../../samples/demo-rain.vtt?no-inline'
import seaText from '../../samples/demo-sea.vtt?no-inline'
import nightText from '../../samples/demo-night.vtt?no-inline'

// 对应 db/07-demo.sql 的公开展映与岗位，不读取本机数据库或上传目录。
const shows = [
  {
    id: 3, title: '雨停之前', cover: 'rain', sample: { video: rain, caption: rainText },
    introduction: '教学楼前，最后一滴雨落下。小林听见身后有人叫他的名字，却没有回头。',
    frameText: '中景。小林停在路口，伞檐遮住了他的表情。', atSecond: 7,
    credits: [{ userId: 1, name: '林远', duties: '导演、摄影' }, { userId: 3, name: '周舟', duties: '剪辑' }],
    job: { id: 1, roleName: '现场收音', capacity: 1, campus: '广兰校区', weekday: '周六', startTime: '16:00', endTime: '18:00',
      equipment: '剧组有录音笔，可自带防风罩', description: '补录雨声与合伞声。需要跟拍三个短镜头，第一次参加也欢迎。' }
  },
  {
    id: 2, title: '海风来信', cover: 'sea', sample: { video: sea, caption: seaText },
    introduction: '毕业那天，三个朋友约定每年都回到同一片海滩。第四年，有人终于赴约。',
    frameText: '逆光，三个人站在海边。', atSecond: 15,
    credits: [{ userId: 2, name: '陈夏', duties: '编剧、导演' }],
    job: { id: 2, roleName: '配音', capacity: 2, campus: '枫林校区', weekday: '周日', startTime: '09:00', endTime: '11:00',
      equipment: '无需自备设备', description: '为毕业回忆片补录一段旁白，提前熟悉两页台词。' }
  },
  {
    id: 1, title: '下一站是海', cover: 'night', sample: { video: night, caption: nightText },
    introduction: '沿着走过无数次的街道回家，他在第三个路口听见了潮声。',
    frameText: '在夜色中跟随一把透明的伞。', atSecond: 7,
    credits: [{ userId: 1, name: '林远', duties: '编剧' }, { userId: 3, name: '周舟', duties: '导演、剪辑' }],
    job: { id: 3, roleName: '场记', capacity: 1, campus: '广兰校区', weekday: '周五', startTime: '18:30', endTime: '20:30',
      equipment: '手机即可', description: '记录夜景补拍镜号及条次，跟组两小时。' }
  }
].map(show => ({
  ...show, durationMs: 22000, published: '2026.12.28', captions: 1, aiNote: '',
  directors: show.credits.find(person => person.duties.includes('导演'))?.name
}))

export function preview(path: string) {
  if (path === '/shows') return shows
  if (path === '/jobs') return shows.map(({ job, id, title, cover }) => ({
    ...job, sampleId: id, filmTitle: title, cover, hiredCount: 0
  }))
  const film = shows.find(show => path === '/shows/' + show.id)
  if (film) return film
  if (path.startsWith('/authors/')) {
    const films = shows.flatMap(show => {
      const credit = show.credits.find(person => path === '/authors/' + person.userId)
      return credit ? [{ ...show, ...credit }] : []
    })
    return { films, jobs: films.map(({ title, job }) => ({ title, id: job.id, role: job.roleName })) }
  }
  throw new Error('此内容不在公开片单内')
}
